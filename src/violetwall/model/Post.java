package violetwall.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A forum post.
 *
 * <p>The stored fields (id through public author name) come from the
 * database and never change on this object. The viewer fields
 * ({@code comments}, {@code liked}, {@code likeCount}) depend on who is
 * looking: {@code Database.findPostDetails(postId, userId)} fills them in,
 * and list queries may leave them at their defaults (no comments, not
 * liked, 0 likes).
 */
public class Post {
    /** Name shown instead of the author's username on anonymous posts and comments. */
    public static final String ANONYMOUS_NAME = "Anonymous";

    private final int postId;
    private final int authorId;
    private final String title;
    private final String content;
    private final Category category;
    private final boolean anonymous;
    private final boolean commentsEnabled;
    private final PostStatus status;
    private final String publicAuthorName;

    private List<Comment> comments = new ArrayList<>();
    private boolean liked;
    private int likeCount;

    /**
     * @param authorId         the real author; kept internally even for anonymous posts
     * @param publicAuthorName the author's username. When {@code anonymous} is
     *                         true it is replaced with {@link #ANONYMOUS_NAME},
     *                         so the real name never reaches the UI.
     */
    public Post(int postId, int authorId, String title, String content, Category category,
                boolean anonymous, boolean commentsEnabled, PostStatus status,
                String publicAuthorName) {
        this.postId = postId;
        this.authorId = authorId;
        this.title = title;
        this.content = content;
        this.category = category;
        this.anonymous = anonymous;
        this.commentsEnabled = commentsEnabled;
        this.status = status;
        this.publicAuthorName = anonymous ? ANONYMOUS_NAME : publicAuthorName;
    }

    public int getPostId() {
        return postId;
    }

    public int getAuthorId() {
        return authorId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public Category getCategory() {
        return category;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    public boolean isCommentsEnabled() {
        return commentsEnabled;
    }

    public PostStatus getStatus() {
        return status;
    }

    /** True if students can see this post (it is neither deleted nor removed). */
    public boolean isVisible() {
        return status == PostStatus.ACTIVE;
    }

    /** The author's username, or {@link #ANONYMOUS_NAME} for an anonymous post. */
    public String getPublicAuthorName() {
        return publicAuthorName;
    }

    /** Read-only view; use {@link #setComments} or {@link #addComment} to change it. */
    public List<Comment> getComments() {
        return Collections.unmodifiableList(comments);
    }

    public void setComments(List<Comment> comments) {
        this.comments = (comments == null) ? new ArrayList<>() : new ArrayList<>(comments);
    }

    /** Appends a comment just saved by {@code DataManager.addComment}, so an open post updates without a reload. */
    public void addComment(Comment comment) {
        comments.add(comment);
    }

    /** Whether the current user has liked this post. */
    public boolean isLiked() {
        return liked;
    }

    public void setLiked(boolean liked) {
        this.liked = liked;
    }

    public int getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(int likeCount) {
        this.likeCount = likeCount;
    }
}
