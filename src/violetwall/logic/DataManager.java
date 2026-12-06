package violetwall.logic;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import violetwall.data.Database;
import violetwall.model.Category;
import violetwall.model.Comment;
import violetwall.model.Post;
import violetwall.model.PostStatus;
import violetwall.model.Report;
import violetwall.model.ReportStatus;
import violetwall.model.Role;
import violetwall.model.User;

/**
 * Business logic between the panels and the {@link Database}.
 *
 * <p>The panels never touch the database: each one calls a DataManager
 * method, and DataManager validates the request against the current
 * session, then reads or writes through {@link Database}. Each public method
 * follows its sequence diagram; the use-case number is in its comment.
 *
 * <p>Failures are reported through return values rather than exceptions,
 * as in the diagrams: {@code null} for a missing object, {@code false} for
 * a rejected action, an empty list for a query with no results or no
 * permission.
 */
public class DataManager {

    // Input limits. Panels can show these in error messages, and the
    // database columns must be at least this long.
    public static final int MAX_TITLE_LENGTH = 100;
    public static final int MAX_CONTENT_LENGTH = 5000;
    public static final int MAX_COMMENT_LENGTH = 1000;
    public static final int MAX_REASON_LENGTH = 500;
    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final int MAX_PASSWORD_LENGTH = 64;

    /** 3-20 characters: letters, digits, dot or underscore (e.g. an NYU NetID). */
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9._]{3,20}");

    // Password hashing: PBKDF2 with a random salt per account. The stored hash
    // has the form "iterations:salt:hash" (Base64), about 80 characters.
    private static final String HASH_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int HASH_ITERATIONS = 120_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    // Built-in administrators as {username, password}, created on launch if
    // missing. Register Account only creates Students, so without these
    // nobody could log in to review reports. Credentials are in the README.
    private static final String[][] DEFAULT_ADMINS = {
            {"admin1", "654321"},
            {"admin2", "132435"},
    };

    private final Database database;
    private User currentUser;

    public DataManager(Database database) {
        this.database = Objects.requireNonNull(database, "database");
        ensureDefaultAdministrators();
    }

    /** The logged-in account, or {@code null} when nobody is logged in. */
    public User getCurrentUser() {
        return currentUser;
    }

    // ------------------------------------------------------------------
    // Browsing and searching
    // ------------------------------------------------------------------

    /**
     * 01 View Post: the home feed.
     *
     * @param categoryId a {@link Category#getId()} value, or
     *                   {@link Category#ALL_CATEGORIES_ID} for every category
     */
    public List<Post> getPosts(int categoryId) {
        if (currentUser == null) {
            return new ArrayList<>();
        }
        return orEmpty(database.findVisiblePosts(categoryId));
    }

    /**
     * 01 View Post: one post with its comments and the current user's like state.
     *
     * @return the post, or {@code null} if it does not exist or is no longer visible
     */
    public Post getPostDetails(int postId) {
        if (currentUser == null) {
            return null;
        }
        Post post = database.findPostDetails(postId, currentUser.getUserId());
        if (post == null || !post.isVisible()) {
            return null;
        }
        return post;
    }

    /**
     * 02 Search Posts: visible posts whose title or content contains the keyword.
     *
     * @param category the category to search in, or {@code null} for all categories
     */
    public List<Post> searchPosts(String keyword, Category category) {
        if (currentUser == null) {
            return new ArrayList<>();
        }
        String trimmed = (keyword == null) ? "" : keyword.trim();
        return orEmpty(database.findMatchingVisiblePosts(trimmed, category));
    }

    /** 14 Browse Own Posts: the current user's visible posts, anonymous ones included. */
    public List<Post> getOwnPosts() {
        if (currentUser == null) {
            return new ArrayList<>();
        }
        return orEmpty(database.findVisiblePostsByAuthor(currentUser.getUserId()));
    }

    // ------------------------------------------------------------------
    // Creating and deleting posts
    // ------------------------------------------------------------------

    /**
     * 03 Create Post, with its extensions 04 Disable Comment and 15 Post Anonymously.
     *
     * @return the saved post (MainGUI then opens it), or {@code null} if the input is invalid
     */
    public Post createPost(String title, String content, Category category,
                           boolean anonymous, boolean commentsEnabled) {
        if (!validatePost(title, content, category, anonymous, commentsEnabled)) {
            return null;
        }
        return database.insertPost(title.trim(), content.trim(), category,
                anonymous, commentsEnabled, currentUser.getUserId());
    }

    /**
     * 05 Delete Own Post (from PostDetailPanel or MyPostsPanel).
     * Only the author can delete, and only a visible post. The record is kept
     * and marked {@link PostStatus#DELETED}.
     */
    public boolean deleteOwnPost(int postId) {
        Post post = database.findPostById(postId);
        if (post == null || !validateDeletion(post.getAuthorId(), post.getStatus())) {
            return false;
        }
        return database.markPostDeleted(postId);
    }

    private boolean validatePost(String title, String content, Category category,
                                 boolean anonymous, boolean commentsEnabled) {
        // Every combination of anonymous and commentsEnabled is allowed.
        return currentUser != null
                && isValidText(title, MAX_TITLE_LENGTH)
                && isValidText(content, MAX_CONTENT_LENGTH)
                && category != null;
    }

    private boolean validateDeletion(int ownerId, PostStatus status) {
        return currentUser != null
                && ownerId == currentUser.getUserId()
                && status == PostStatus.ACTIVE;
    }

    // ------------------------------------------------------------------
    // Likes, comments and reports
    // ------------------------------------------------------------------

    /**
     * 06 Like/Unlike Post: likes the post if the current user has not liked
     * it yet, otherwise removes the like.
     *
     * <p>PostDetailPanel already knows the old state from {@link Post#isLiked()},
     * so the new state is its opposite: call
     * {@code updateLikeButton(!post.isLiked(), count)} and update the post's
     * {@code liked} and {@code likeCount}.
     *
     * @return the new like count, or -1 if nobody is logged in or the update failed
     */
    public int toggleLike(int postId) {
        if (currentUser == null) {
            return -1;
        }
        int userId = currentUser.getUserId();
        boolean success = database.hasLike(userId, postId)
                ? database.deleteLike(userId, postId)
                : database.insertLike(userId, postId);
        if (!success) {
            return -1;
        }
        return database.countLikes(postId);
    }

    /**
     * 07 Comment on Post.
     *
     * @return the saved comment, or {@code null} if the post is not visible,
     *         its comments are disabled, or the text is invalid
     */
    public Comment addComment(int postId, String content, boolean anonymous) {
        if (currentUser == null) {
            return null;
        }
        Post post = database.findPostById(postId);
        if (post == null || !validateComment(content, post.getStatus(), post.isCommentsEnabled())) {
            return null;
        }
        return database.insertComment(postId, currentUser.getUserId(), content.trim(), anonymous);
    }

    /**
     * 08 Report Post: saves a {@link ReportStatus#PENDING} report.
     * The post stays visible until an administrator removes it.
     */
    public boolean reportPost(int postId, String reason) {
        if (currentUser == null || !validateReport(postId, reason)) {
            return false;
        }
        int reportId = database.insertPendingReport(postId, currentUser.getUserId(), reason.trim());
        return reportId > 0;
    }

    private boolean validateComment(String content, PostStatus status, boolean commentsEnabled) {
        return status == PostStatus.ACTIVE
                && commentsEnabled
                && isValidText(content, MAX_COMMENT_LENGTH);
    }

    private boolean validateReport(int postId, String reason) {
        if (!isValidText(reason, MAX_REASON_LENGTH)) {
            return false;
        }
        Post post = database.findPostById(postId);
        return post != null && post.isVisible();
    }

    // ------------------------------------------------------------------
    // Moderation (administrator only)
    // ------------------------------------------------------------------

    /** 09 Process Report: the list of reports waiting for review. */
    public List<Report> getPendingReports() {
        if (!checkAdministrator()) {
            return new ArrayList<>();
        }
        return orEmpty(database.findPendingReports());
    }

    /** 09 Process Report: one report together with the reported post. */
    public Report getReportDetails(int reportId) {
        if (!checkAdministrator()) {
            return null;
        }
        return database.findReportWithPost(reportId);
    }

    /** 09 Process Report: marks the report processed and leaves the post visible. */
    public boolean processReport(int reportId) {
        if (!checkAdministrator()) {
            return false;
        }
        return database.markReportProcessed(reportId, currentUser.getUserId());
    }

    /**
     * 10 Remove Post (extends Process Report): hides the reported post and
     * marks the report processed, in one database transaction.
     */
    public boolean removeReportedPost(int reportId) {
        if (!checkAdministrator()) {
            return false;
        }
        Report report = database.findReportWithPost(reportId);
        if (report == null || report.getStatus() != ReportStatus.PENDING) {
            return false;
        }
        return database.removePostAndProcessReport(report.getPostId(), reportId,
                currentUser.getUserId());
    }

    private boolean checkAdministrator() {
        return currentUser != null && currentUser.getRole() == Role.ADMINISTRATOR;
    }

    // ------------------------------------------------------------------
    // Authentication
    // ------------------------------------------------------------------

    /**
     * 11 Register Account: creates a Student account with a salted password hash.
     *
     * @return {@code false} if the username is taken or invalid, or the password is invalid
     */
    public boolean registerStudent(String username, String password) {
        if (username == null || !USERNAME_PATTERN.matcher(username.trim()).matches()) {
            return false;
        }
        String name = username.trim();
        boolean available = database.isUsernameAvailable(name);
        String passwordHash = validateAndHash(password);
        if (!available || passwordHash == null) {
            return false;
        }
        return database.insertAccount(name, passwordHash, Role.STUDENT);
    }

    /**
     * 12 Login: starts a session for a Student or an Administrator.
     *
     * @return the logged-in account (MainGUI opens the home screen for its
     *         role), or {@code null} if the username or password is wrong
     */
    public User login(String username, String password) {
        if (username == null || password == null) {
            return null;
        }
        User account = database.findAccountByUsername(username.trim());
        if (account == null || !verifyPassword(password, account.getPasswordHash())) {
            return null;
        }
        setCurrentUser(account);
        return account;
    }

    /** 13 Logout: ends the session. Stored forum data is unchanged. */
    public void logout() {
        clearCurrentUser();
    }

    /**
     * Creates each built-in administrator account that does not exist yet.
     * A fresh database therefore always has them, and an existing database
     * gets them on its next launch. An existing account is left as it is:
     * its password is not reset, and a student account that already uses
     * the name is never promoted.
     */
    private void ensureDefaultAdministrators() {
        for (String[] admin : DEFAULT_ADMINS) {
            String username = admin[0];
            if (!database.isUsernameAvailable(username)) {
                User existing = database.findAccountByUsername(username);
                if (existing == null || !existing.isAdministrator()) {
                    System.err.println("Could not create administrator \"" + username
                            + "\": the username is already taken by a student account.");
                }
                continue;
            }
            database.insertAccount(username, validateAndHash(admin[1]), Role.ADMINISTRATOR);
        }
    }

    /** Returns the salted hash to store, or {@code null} if the password is not acceptable. */
    private String validateAndHash(String password) {
        if (password == null || password.isBlank()
                || password.length() < MIN_PASSWORD_LENGTH
                || password.length() > MAX_PASSWORD_LENGTH) {
            return null;
        }
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(password, salt, HASH_ITERATIONS, HASH_BITS);
        Base64.Encoder base64 = Base64.getEncoder();
        return HASH_ITERATIONS + ":" + base64.encodeToString(salt) + ":" + base64.encodeToString(hash);
    }

    private boolean verifyPassword(String password, String passwordHash) {
        if (passwordHash == null) {
            return false;
        }
        String[] parts = passwordHash.split(":");
        if (parts.length != 3) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[0]);
            byte[] salt = Base64.getDecoder().decode(parts[1]);
            byte[] expected = Base64.getDecoder().decode(parts[2]);
            byte[] actual = pbkdf2(password, salt, iterations, expected.length * 8);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException malformedHash) {
            return false;
        }
    }

    private void setCurrentUser(User account) {
        this.currentUser = account;
    }

    private void clearCurrentUser() {
        this.currentUser = null;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static byte[] pbkdf2(String password, byte[] salt, int iterations, int keyBits) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, keyBits);
        try {
            return SecretKeyFactory.getInstance(HASH_ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(HASH_ALGORITHM + " is not available", e);
        } finally {
            spec.clearPassword();
        }
    }

    /** True if the text is not blank and, once trimmed, fits within {@code maxLength}. */
    private static boolean isValidText(String text, int maxLength) {
        return text != null && !text.isBlank() && text.trim().length() <= maxLength;
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return (list == null) ? new ArrayList<>() : list;
    }
}
