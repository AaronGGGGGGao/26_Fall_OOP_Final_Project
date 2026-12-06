package violetwall.data;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import violetwall.model.Category;
import violetwall.model.Comment;
import violetwall.model.Post;
import violetwall.model.PostStatus;
import violetwall.model.Report;
import violetwall.model.ReportStatus;
import violetwall.model.Role;
import violetwall.model.User;

public class Database {
    // Database connection url
    private static final String DATABASE_URL = "jdbc:sqlite:database/violetwall.db?foreign_keys=on";

    // Define commonly-used queries as static attributes
    private static final String CATEGORY_ENUM_NAME = """
            CASE c.name
                WHEN 'Academics' THEN 'ACADEMICS'
                WHEN 'Campus Life' THEN 'CAMPUS_LIFE'
                WHEN 'Career & Opportunities' THEN 'CAREER_OPPORTUNITIES'
                WHEN 'General Discussion' THEN 'GENERAL_DISCUSSION'
            END
            """;
    private static final String POST_COLUMNS =
            "p.id AS post_id, p.author_id, p.title, p.body, " + CATEGORY_ENUM_NAME + " AS category_name, " + """
            p.is_anonymous, p.comments_enabled,
            CASE WHEN p.is_anonymous = 0 THEN u.username END AS public_author_name,
            (SELECT COUNT(*) FROM post_likes WHERE post_id = p.id) AS like_count
            """;
    private static final String POST_STATUS = """
            CASE
                WHEN EXISTS (SELECT 1 FROM reports WHERE post_id = p.id AND decision = 'remove')
                    THEN 'REMOVED'
                WHEN p.author_deleted_at IS NOT NULL THEN 'DELETED'
                ELSE 'ACTIVE'
            END AS post_status
            """;
    private static final String POST_FROM = """
            FROM posts AS p
            JOIN categories AS c ON c.id = p.category_id
            JOIN users AS u ON u.id = p.author_id
            """;
    private static final String VISIBLE_POST_FROM =
            POST_FROM + "JOIN visible_posts AS v ON v.id = p.id\n";
    private static final String VISIBLE_POSTS = "SELECT " + POST_COLUMNS + VISIBLE_POST_FROM;
    private static final String POST_ORDER = " ORDER BY p.created_at DESC, p.id DESC";

    private static final String REVIEW_REPORT = """
            UPDATE reports
            SET decision = ?, reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP
            WHERE id = ? AND decision IS NULL
              AND EXISTS (SELECT 1 FROM users WHERE id = ? AND role = 'admin')
            """;

    // Database connection reference
    private Connection connection;

    // Constructor - initialize SQLite connection
    public Database() {
        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             Statement statement = opened.createStatement()) {
                // Check if foreign key is open
            try (ResultSet rows = statement.executeQuery("PRAGMA foreign_keys")) {
                if (!rows.next() || !rows.getBoolean(1)) {
                    throw new SQLException("SQLite foreign keys could not be enabled");
                }
            }

            // Check is Database has been initialized
            statement.execute("BEGIN IMMEDIATE");
            boolean initialized;
            try (ResultSet rows = statement.executeQuery("""
                    SELECT EXISTS (
                        SELECT 1 FROM sqlite_schema WHERE type = 'view' AND name = 'visible_posts'
                    )
                    """)) {
                initialized = rows.next() && rows.getBoolean(1);
            }

            if (!initialized) {
                String schema = Files.readString(Path.of("database", "schema.sql"));
                String begin = "BEGIN TRANSACTION;";
                int start = schema.indexOf(begin);
                int end = schema.lastIndexOf("COMMIT;");
                if (start < 0 || end <= start + begin.length()) {
                    throw new IOException("Expected database/schema.sql to be wrapped in a transaction");
                }
                statement.executeUpdate(schema.substring(start + begin.length(), end));
            }
            statement.execute("COMMIT");
        } catch (IOException | SQLException exception) {
            throw new IllegalStateException("Could not initialize local SQLite database at database/violetwall.db",
                    exception);
        }
    }

    // Below are methods for the class
    public synchronized List<Post> findVisiblePosts(int categoryId) {
        boolean allCategories = categoryId == Category.ALL_CATEGORIES_ID;
        String sql = VISIBLE_POSTS + (allCategories ? "" : "WHERE p.category_id = ?") + POST_ORDER;

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            if (!allCategories) {
                statement.setInt(1, categoryId);
            }
            try (ResultSet rows = statement.executeQuery()) {
                List<Post> posts = new ArrayList<>();

                while (rows.next()) {
                    Post post = new Post(rows.getInt("post_id"), rows.getInt("author_id"),
                            rows.getString("title"), rows.getString("body"),
                            Category.valueOf(rows.getString("category_name")),
                            rows.getBoolean("is_anonymous"), rows.getBoolean("comments_enabled"),
                            PostStatus.ACTIVE, rows.getString("public_author_name"));
                    post.setLikeCount(rows.getInt("like_count"));
                    posts.add(post);
                }

                return posts;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not find visible posts", exception);
        }
    }

    public synchronized Post findPostDetails(int postId, int userId) {
        String sql = "SELECT " + POST_COLUMNS + """
                , EXISTS (SELECT 1 FROM post_likes WHERE post_id = p.id AND user_id = ?) AS liked,
                cm.id AS comment_id, cm.author_id AS commenter_id,
                cm.body AS comment_body, cm.is_anonymous AS comment_anonymous,
                CASE WHEN cm.is_anonymous = 0 THEN commenter.username END AS comment_author_name
                """ + VISIBLE_POST_FROM + """
                LEFT JOIN comments AS cm ON cm.post_id = p.id
                LEFT JOIN users AS commenter ON commenter.id = cm.author_id
                WHERE p.id = ?
                ORDER BY cm.created_at, cm.id
                """;

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, postId);

            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }

                int authorId = rows.getInt("author_id");
                String title = rows.getString("title");
                String content = rows.getString("body");
                Category category = Category.valueOf(rows.getString("category_name"));
                boolean anonymous = rows.getBoolean("is_anonymous");
                boolean commentsEnabled = rows.getBoolean("comments_enabled");
                String publicAuthorName = rows.getString("public_author_name");
                boolean liked = rows.getBoolean("liked");
                int likeCount = rows.getInt("like_count");

                List<Comment> comments = new ArrayList<>();
                do {
                    int commentId = rows.getInt("comment_id");
                    if (!rows.wasNull()) {
                        comments.add(new Comment(commentId, postId, rows.getInt("commenter_id"),
                                rows.getString("comment_body"), rows.getBoolean("comment_anonymous"),
                                rows.getString("comment_author_name")));
                    }
                } while (rows.next());

                Post post = new Post(postId, authorId, title, content, category, anonymous, commentsEnabled,
                        PostStatus.ACTIVE, publicAuthorName);

                post.setComments(comments);
                post.setLiked(liked);
                post.setLikeCount(likeCount);

                return post;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not load post details", exception);
        }
    }

    // A blank keyword and a null category each leave that search filter unset
    public synchronized List<Post> findMatchingVisiblePosts(String keyword, Category category) {
        String term = keyword == null ? "" : keyword.strip();
        String name = category == null ? null : category.name();
        String sql = VISIBLE_POSTS + """
                WHERE (instr(lower(p.title), lower(?)) > 0 OR instr(lower(p.body), lower(?)) > 0)
                  AND (? IS NULL OR
                """ + CATEGORY_ENUM_NAME + " = ?)" + POST_ORDER;

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setString(1, term);
            statement.setString(2, term);
            statement.setString(3, name);
            statement.setString(4, name);
            try (ResultSet rows = statement.executeQuery()) {
                List<Post> posts = new ArrayList<>();

                while (rows.next()) {
                    Post post = new Post(rows.getInt("post_id"), rows.getInt("author_id"),
                            rows.getString("title"), rows.getString("body"),
                            Category.valueOf(rows.getString("category_name")),
                            rows.getBoolean("is_anonymous"), rows.getBoolean("comments_enabled"),
                            PostStatus.ACTIVE, rows.getString("public_author_name"));
                    post.setLikeCount(rows.getInt("like_count"));
                    posts.add(post);
                }

                return posts;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not search visible posts", exception);
        }
    }

    public synchronized Post insertPost(String title, String content, Category category,
                                        boolean anonymous, boolean commentsEnabled, int authorId) {
        if (title == null || title.isBlank() || content == null || content.isBlank() || category == null) {
            return null;
        }

        String sql = """
                INSERT INTO posts (title, body, category_id, is_anonymous, comments_enabled, author_id)
                SELECT ?, ?, c.id, ?, ?, u.id
                FROM categories AS c CROSS JOIN users AS u
                WHERE u.id = ? AND
                """ + CATEGORY_ENUM_NAME + " = ? RETURNING id";

        try (Connection opened = DriverManager.getConnection(DATABASE_URL)) {
            connection = opened;
            opened.setAutoCommit(false);
            try {
                Integer postId;
                try (PreparedStatement statement = opened.prepareStatement(sql)) {
                    statement.setString(1, title);
                    statement.setString(2, content);
                    statement.setBoolean(3, anonymous);
                    statement.setBoolean(4, commentsEnabled);
                    statement.setInt(5, authorId);
                    statement.setString(6, category.name());
                    try (ResultSet rows = statement.executeQuery()) {
                        postId = rows.next() ? rows.getInt(1) : null;
                    }
                }

                Post post = postId == null ? null : findPostById(postId);
                opened.commit();

                return post;
            } catch (SQLException | RuntimeException | Error failure) {
                try {
                    opened.rollback();
                } catch (SQLException cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
                throw failure;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not insert post", exception);
        } finally {
            connection = null;
        }
    }

    public synchronized List<Post> findVisiblePostsByAuthor(int userId) {
        String sql = VISIBLE_POSTS + "WHERE p.author_id = ?" + POST_ORDER;

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                List<Post> posts = new ArrayList<>();
                while (rows.next()) {
                    Post post = new Post(rows.getInt("post_id"), rows.getInt("author_id"),
                            rows.getString("title"), rows.getString("body"),
                            Category.valueOf(rows.getString("category_name")),
                            rows.getBoolean("is_anonymous"), rows.getBoolean("comments_enabled"),
                            PostStatus.ACTIVE, rows.getString("public_author_name"));
                    post.setLikeCount(rows.getInt("like_count"));
                    posts.add(post);
                }

                return posts;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not find posts by author", exception);
        }
    }

    public synchronized Post findPostById(int postId) {
        String sql = "SELECT " + POST_COLUMNS + ", " + POST_STATUS + POST_FROM + "WHERE p.id = ?";
        try (Connection opened = connection == null ? DriverManager.getConnection(DATABASE_URL) : null;
             PreparedStatement statement = (opened == null ? connection : opened).prepareStatement(sql)) {
            statement.setInt(1, postId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }

                Post post = new Post(rows.getInt("post_id"), rows.getInt("author_id"),
                        rows.getString("title"), rows.getString("body"),
                        Category.valueOf(rows.getString("category_name")),
                        rows.getBoolean("is_anonymous"), rows.getBoolean("comments_enabled"),
                        PostStatus.valueOf(rows.getString("post_status")),
                        rows.getString("public_author_name"));
                post.setLikeCount(rows.getInt("like_count"));

                return post;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not find post", exception);
        }
    }

    public synchronized boolean markPostDeleted(int postId) {
        String sql = """
                UPDATE posts SET author_deleted_at = CURRENT_TIMESTAMP
                WHERE id = ? AND EXISTS (SELECT 1 FROM visible_posts WHERE id = posts.id)
                """;

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setInt(1, postId);

            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not delete post", exception);
        }
    }

    public synchronized boolean hasLike(int userId, int postId) {
        String sql = "SELECT EXISTS (SELECT 1 FROM post_likes WHERE user_id = ? AND post_id = ?)";
        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, postId);
            
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not check like", exception);
        }
    }

    public synchronized boolean insertLike(int userId, int postId) {
        String sql = """
                INSERT INTO post_likes (post_id, user_id)
                SELECT v.id, u.id FROM visible_posts AS v CROSS JOIN users AS u
                WHERE v.id = ? AND u.id = ?
                ON CONFLICT (post_id, user_id) DO NOTHING
                """;

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setInt(1, postId);
            statement.setInt(2, userId);

            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not add like", exception);
        }
    }

    public synchronized boolean deleteLike(int userId, int postId) {
        String sql = "DELETE FROM post_likes WHERE user_id = ? AND post_id = ?";

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, postId);

            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not remove like", exception);
        }
    }

    public synchronized int countLikes(int postId) {
        String sql = "SELECT COUNT(*) FROM post_likes WHERE post_id = ?";

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setInt(1, postId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();

                return rows.getInt(1);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not count likes", exception);
        }
    }

    public synchronized Comment insertComment(int postId, int authorId, String content, boolean anonymous) {
        if (content == null || content.isBlank()) {
            return null;
        }

        String sql = """
                INSERT INTO comments (post_id, author_id, body, is_anonymous)
                SELECT v.id, u.id, ?, ? FROM visible_posts AS v CROSS JOIN users AS u
                WHERE v.id = ? AND v.comments_enabled = 1 AND u.id = ?
                RETURNING id, CASE WHEN is_anonymous = 0 THEN
                    (SELECT username FROM users WHERE id = comments.author_id) END AS public_author_name
                """;

        try (Connection opened = DriverManager.getConnection(DATABASE_URL)) {
            opened.setAutoCommit(false);
            try {
                Comment comment;
                try (PreparedStatement statement = opened.prepareStatement(sql)) {
                    statement.setString(1, content);
                    statement.setBoolean(2, anonymous);
                    statement.setInt(3, postId);
                    statement.setInt(4, authorId);
                    try (ResultSet rows = statement.executeQuery()) {
                        comment = rows.next()
                                ? new Comment(rows.getInt("id"), postId, authorId, content, anonymous,
                                        rows.getString("public_author_name"))
                                : null;
                    }
                }
                opened.commit();

                return comment;
            } catch (SQLException | RuntimeException | Error failure) {
                try {
                    opened.rollback();
                } catch (SQLException cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
                throw failure;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not insert comment", exception);
        }
    }

    // Returns the new report ID, or 0 if the report could not be submitted
    public synchronized int insertPendingReport(int postId, int reporterId, String reason) {
        if (reason == null || reason.isBlank()) {
            return 0;
        }

        String sql = """
                INSERT INTO reports (post_id, reporter_id, reason)
                SELECT v.id, u.id, ? FROM visible_posts AS v CROSS JOIN users AS u
                WHERE v.id = ? AND u.id = ?
                ON CONFLICT (post_id, reporter_id) DO NOTHING
                RETURNING id
                """;

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setString(1, reason);
            statement.setInt(2, postId);
            statement.setInt(3, reporterId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getInt(1) : 0;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not submit report", exception);
        }
    }

    // Lists pending reports. Use findReportWithPost to load the associated post
    public synchronized List<Report> findPendingReports() {
        String sql = """
                SELECT id, post_id, reporter_id, reason
                FROM reports
                WHERE decision IS NULL
                ORDER BY created_at, id
                """;

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<Report> reports = new ArrayList<>();
            while (rows.next()) {
                reports.add(new Report(rows.getInt("id"), rows.getInt("post_id"), rows.getInt("reporter_id"),
                        rows.getString("reason"), ReportStatus.PENDING, null));
            }

            return reports;
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not list pending reports", exception);
        }
    }

    public synchronized Report findReportWithPost(int reportId) {
        String sql = "SELECT post_id, reporter_id, reason, decision FROM reports WHERE id = ?";

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            connection = opened;
            statement.setInt(1, reportId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                int postId = rows.getInt("post_id");
                ReportStatus status = rows.getString("decision") == null
                        ? ReportStatus.PENDING : ReportStatus.PROCESSED;

                return new Report(reportId, postId, rows.getInt("reporter_id"), rows.getString("reason"),
                        status, findPostById(postId));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not find report", exception);
        } finally {
            connection = null;
        }
    }

    public synchronized boolean markReportProcessed(int reportId, int reviewerId) {
        if (reviewerId <= 0) {
            return false;
        }

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(REVIEW_REPORT)) {
            statement.setString(1, "dismiss");
            statement.setInt(2, reviewerId);
            statement.setInt(3, reportId);
            statement.setInt(4, reviewerId);

            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not process report", exception);
        }
    }

    public synchronized boolean removePostAndProcessReport(int postId, int reportId, int reviewerId) {
        if (reviewerId <= 0) {
            return false;
        }

        // The remove decision also hides the post through the visible_posts view
        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(REVIEW_REPORT + " AND post_id = ?")) {
            statement.setString(1, "remove");
            statement.setInt(2, reviewerId);
            statement.setInt(3, reportId);
            statement.setInt(4, reviewerId);
            statement.setInt(5, postId);

            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not remove reported post", exception);
        }
    }

    public synchronized boolean isUsernameAvailable(String username) {
        if (username == null || username.isBlank() || !username.equals(username.strip())) {
            return false;
        }

        String sql = "SELECT NOT EXISTS (SELECT 1 FROM users WHERE username = ?)";
        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not check username availability", exception);
        }
    }

    public synchronized boolean insertAccount(String username, String passwordHash, Role role) {
        if (username == null || username.isBlank() || !username.equals(username.strip())
                || passwordHash == null || passwordHash.isEmpty() || role == null) {
            return false;
        }

        String storedRole = switch (role) {
            case STUDENT -> "student";
            case ADMINISTRATOR -> "admin";
            default -> throw new IllegalArgumentException("Unknown account role: " + role.name());
        };

        String sql = """
                INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?)
                ON CONFLICT (username) DO NOTHING
                """;

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, passwordHash);
            statement.setString(3, storedRole);

            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not insert account", exception);
        }
    }

    public synchronized User findAccountByUsername(String username) {
        String sql = "SELECT id, username, password_hash, role FROM users WHERE username = ?";

        try (Connection opened = DriverManager.getConnection(DATABASE_URL);
             PreparedStatement statement = opened.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                Role role = switch (rows.getString("role")) {
                    case "student" -> Role.STUDENT;
                    case "admin" -> Role.ADMINISTRATOR;
                    default -> throw new SQLException("Unknown account role");
                };

                return new User(rows.getInt("id"), rows.getString("username"),
                        rows.getString("password_hash"), role);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not find account", exception);
        }
    }
}
