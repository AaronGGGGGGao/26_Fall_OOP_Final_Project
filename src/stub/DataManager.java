import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * TEMPORARY in-memory DataManager so the GUI can be run and tested before the real
 * DataManager + Database are ready. Public method signatures follow the class diagram
 * (plus getCurrentUser(), which the GUI needs). Delete this file when the real one is merged.
 *
 * Demo accounts: student alice / alice123, student bob / bob123, admin admin / admin123
 */
public class DataManager {
    private User currentUser;

    private final Map<String, User> accounts = new HashMap<>();
    private final Map<String, String> passwords = new HashMap<>();
    private final Map<Integer, Post> posts = new HashMap<>();
    private final Map<Integer, List<Comment>> comments = new HashMap<>();
    private final Map<Integer, Set<Integer>> likes = new HashMap<>();
    private final Map<Integer, Report> reports = new HashMap<>();
    private int nextUserId = 1, nextPostId = 1, nextCommentId = 1, nextReportId = 1;

    public DataManager() {
        addAccount("admin", "admin123", Role.ADMINISTRATOR);
        User alice = addAccount("alice", "alice123", Role.STUDENT);
        User bob = addAccount("bob", "bob123", Role.STUDENT);
        seedPost(alice, "Best study spots near Bobst?", "Bobst is always packed during finals. "
                + "Where else do you study? Looking for somewhere quiet with outlets.", Category.ACADEMICS, false);
        seedPost(bob, "Is CS-UY 2124 worth taking with Data Structures?", "Planning next semester, "
                + "wondering if the workload is manageable.", Category.ACADEMICS, true);
        seedPost(alice, "Lost AirPods in Tandon MakerSpace", "White case with a sticker. "
                + "Please message me if you found them!", Category.CAMPUS_LIFE, false);
        seedPost(bob, "Summer SWE internship timeline", "When did everyone start applying? "
                + "Feels like everything opened in August.", Category.CAREER_OPPORTUNITIES, false);
        comments.get(1).add(new Comment(nextCommentId++, 1, bob.getUserId(), "Dibner 4th floor!", false));
        likes.get(1).add(bob.getUserId());
        int r = nextReportId++;
        reports.put(r, new Report(r, 3, bob.getUserId(), "Looks like spam", ReportStatus.PENDING, null));
    }

    // ---------- posts ----------

    /** categoryId: 0 = all categories, otherwise Category.ordinal() + 1. */
    public List<Post> getPosts(int categoryId) {
        List<Post> result = new ArrayList<>();
        for (Post p : posts.values()) {
            if (p.getStatus() == PostStatus.ACTIVE
                    && (categoryId == 0 || p.getCategory().ordinal() + 1 == categoryId)) {
                result.add(snapshot(p));
            }
        }
        result.sort((a, b) -> b.getPostId() - a.getPostId());   // newest first
        return result;
    }

    public Post getPostDetails(int postId) {
        Post p = posts.get(postId);
        if (p == null || p.getStatus() != PostStatus.ACTIVE) return null;
        return snapshot(p);
    }

    public List<Post> searchPosts(String keyword, Category category) {
        String k = keyword == null ? "" : keyword.toLowerCase();
        List<Post> result = new ArrayList<>();
        for (Post p : getPosts(category == null ? 0 : category.ordinal() + 1)) {
            if (p.getTitle().toLowerCase().contains(k) || p.getContent().toLowerCase().contains(k)) {
                result.add(p);
            }
        }
        return result;
    }

    public Post createPost(String title, String content, Category category,
                           boolean anonymous, boolean commentsEnabled) {
        if (currentUser == null || !validatePost(title, content, category, anonymous, commentsEnabled)) {
            return null;
        }
        int id = nextPostId++;
        Post p = new Post(id, currentUser.getUserId(), title, content, category, anonymous,
                commentsEnabled, PostStatus.ACTIVE, anonymous ? "Anonymous" : currentUser.getUsername());
        posts.put(id, p);
        comments.put(id, new ArrayList<>());
        likes.put(id, new HashSet<>());
        return snapshot(p);
    }

    public List<Post> getOwnPosts() {
        List<Post> result = new ArrayList<>();
        if (currentUser == null) return result;
        for (Post p : getPosts(0)) {
            if (p.getAuthorId() == currentUser.getUserId()) result.add(p);
        }
        return result;
    }

    public boolean deleteOwnPost(int postId) {
        Post p = posts.get(postId);
        if (p == null || currentUser == null) return false;
        if (!validateDeletion(p.getAuthorId(), p.getStatus())) return false;
        p.setStatus(PostStatus.DELETED);
        return true;
    }

    // ---------- likes and comments ----------

    /** Toggles the current user's like and returns the new like count (-1 on failure). */
    public int toggleLike(int postId) {
        Post p = posts.get(postId);
        if (p == null || currentUser == null || p.getStatus() != PostStatus.ACTIVE) return -1;
        Set<Integer> set = likes.get(postId);
        if (!set.remove(currentUser.getUserId())) set.add(currentUser.getUserId());
        return set.size();
    }

    public Comment addComment(int postId, String content, boolean anonymous) {
        Post p = posts.get(postId);
        if (p == null || currentUser == null
                || !validateComment(content, p.getStatus(), p.isCommentsEnabled())) {
            return null;
        }
        Comment c = new Comment(nextCommentId++, postId, currentUser.getUserId(), content, anonymous);
        comments.get(postId).add(c);
        return c;
    }

    // ---------- reports ----------

    public boolean reportPost(int postId, String reason) {
        if (currentUser == null || !validateReport(postId, reason)) return false;
        int id = nextReportId++;
        reports.put(id, new Report(id, postId, currentUser.getUserId(), reason, ReportStatus.PENDING, null));
        return true;
    }

    public List<Report> getPendingReports() {
        List<Report> result = new ArrayList<>();
        if (!checkAdministrator()) return result;
        for (Report r : reports.values()) {
            if (r.getStatus() == ReportStatus.PENDING) {
                r.setPost(posts.get(r.getPostId()));
                result.add(r);
            }
        }
        return result;
    }

    public Report getReportDetails(int reportId) {
        if (!checkAdministrator()) return null;
        Report r = reports.get(reportId);
        if (r != null) r.setPost(posts.get(r.getPostId()));
        return r;
    }

    public boolean processReport(int reportId) {
        Report r = reports.get(reportId);
        if (!checkAdministrator() || r == null) return false;
        r.setStatus(ReportStatus.PROCESSED);
        return true;
    }

    public boolean removeReportedPost(int reportId) {
        Report r = reports.get(reportId);
        if (!checkAdministrator() || r == null) return false;
        Post p = posts.get(r.getPostId());
        if (p != null) p.setStatus(PostStatus.REMOVED);
        r.setStatus(ReportStatus.PROCESSED);
        return true;
    }

    // ---------- authentication ----------

    public boolean registerStudent(String username, String password) {
        if (username == null || username.isEmpty() || accounts.containsKey(username)) return false;
        if (validateAndHash(password) == null) return false;
        addAccount(username, password, Role.STUDENT);
        return true;
    }

    public User login(String username, String password) {
        User u = accounts.get(username);
        if (u == null || !verifyPassword(password, passwords.get(username))) return null;
        setCurrentUser(u);
        return u;
    }

    public void logout() {
        clearCurrentUser();
    }

    /** Needed by the GUI (show Delete only on own posts, show who is signed in). */
    public User getCurrentUser() {
        return currentUser;
    }

    // ---------- private helpers ----------

    private boolean validatePost(String title, String content, Category category,
                                 boolean anonymous, boolean commentsEnabled) {
        return title != null && !title.isBlank() && title.length() <= 120
                && content != null && !content.isBlank() && category != null;
    }

    private boolean validateDeletion(int ownerId, PostStatus status) {
        return currentUser != null && ownerId == currentUser.getUserId() && status == PostStatus.ACTIVE;
    }

    private boolean validateComment(String content, PostStatus status, boolean commentsEnabled) {
        return content != null && !content.isBlank() && status == PostStatus.ACTIVE && commentsEnabled;
    }

    private boolean validateReport(int postId, String reason) {
        Post p = posts.get(postId);
        return p != null && p.getStatus() == PostStatus.ACTIVE && reason != null && !reason.isBlank();
    }

    private boolean checkAdministrator() {
        return currentUser != null && currentUser.getRole() == Role.ADMINISTRATOR;
    }

    private String validateAndHash(String password) {
        return (password == null || password.length() < 6) ? null : "plain:" + password;
    }

    private boolean verifyPassword(String password, String passwordHash) {
        return passwordHash != null && passwordHash.equals("plain:" + password);
    }

    private void setCurrentUser(User account) { currentUser = account; }

    private void clearCurrentUser() { currentUser = null; }

    private User addAccount(String username, String password, Role role) {
        User u = new User(nextUserId++, username, validateAndHash(password), role);
        accounts.put(username, u);
        passwords.put(username, u.getPasswordHash());
        return u;
    }

    private void seedPost(User author, String title, String content, Category category, boolean anonymous) {
        int id = nextPostId++;
        posts.put(id, new Post(id, author.getUserId(), title, content, category, anonymous, true,
                PostStatus.ACTIVE, anonymous ? "Anonymous" : author.getUsername()));
        comments.put(id, new ArrayList<>());
        likes.put(id, new HashSet<>());
    }

    /** Copy with the current user's like state, like count and comments filled in. */
    private Post snapshot(Post p) {
        Post copy = new Post(p.getPostId(), p.getAuthorId(), p.getTitle(), p.getContent(), p.getCategory(),
                p.isAnonymous(), p.isCommentsEnabled(), p.getStatus(), p.getPublicAuthorName());
        Set<Integer> set = likes.get(p.getPostId());
        copy.setLikeCount(set.size());
        copy.setLiked(currentUser != null && set.contains(currentUser.getUserId()));
        copy.setComments(new ArrayList<>(comments.get(p.getPostId())));
        return copy;
    }
}
