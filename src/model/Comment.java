public class Comment {
    private int commentId;
    private int postId;
    private int authorId;
    private String content;
    private boolean anonymous;

    public Comment(int commentId, int postId, int authorId, String content, boolean anonymous) {
        this.commentId = commentId;
        this.postId = postId;
        this.authorId = authorId;
        this.content = content;
        this.anonymous = anonymous;
    }

    public int getCommentId() { return commentId; }
    public int getPostId() { return postId; }
    public int getAuthorId() { return authorId; }
    public String getContent() { return content; }
    public boolean isAnonymous() { return anonymous; }
}
