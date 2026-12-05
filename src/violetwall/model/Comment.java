package violetwall.model;

/**
 * A comment on a post.
 *
 * <p>Like {@link Post}, a comment keeps its real author id internally and
 * shows {@link Post#ANONYMOUS_NAME} in place of the username when it was
 * posted anonymously.
 */
public class Comment {
    private final int commentId;
    private final int postId;
    private final int authorId;
    private final String content;
    private final boolean anonymous;
    private final String publicAuthorName;

    /**
     * @param publicAuthorName the author's username; replaced with
     *                         {@link Post#ANONYMOUS_NAME} when {@code anonymous} is true
     */
    public Comment(int commentId, int postId, int authorId, String content,
                   boolean anonymous, String publicAuthorName) {
        this.commentId = commentId;
        this.postId = postId;
        this.authorId = authorId;
        this.content = content;
        this.anonymous = anonymous;
        this.publicAuthorName = anonymous ? Post.ANONYMOUS_NAME : publicAuthorName;
    }

    public int getCommentId() {
        return commentId;
    }

    public int getPostId() {
        return postId;
    }

    public int getAuthorId() {
        return authorId;
    }

    public String getContent() {
        return content;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    /** The author's username, or {@link Post#ANONYMOUS_NAME} for an anonymous comment. */
    public String getPublicAuthorName() {
        return publicAuthorName;
    }
}
