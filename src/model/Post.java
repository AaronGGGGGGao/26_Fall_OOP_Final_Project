import java.util.ArrayList;
import java.util.List;

public class Post {
    private int postId;
    private int authorId;
    private String title;
    private String content;
    private Category category;
    private boolean anonymous;
    private boolean commentsEnabled;
    private PostStatus status;
    private String publicAuthorName;          // "Anonymous" when anonymous
    private List<Comment> comments = new ArrayList<>();
    private boolean liked;                    // whether the CURRENT user liked it
    private int likeCount;

    public Post(int postId, int authorId, String title, String content, Category category,
                boolean anonymous, boolean commentsEnabled, PostStatus status, String publicAuthorName) {
        this.postId = postId;
        this.authorId = authorId;
        this.title = title;
        this.content = content;
        this.category = category;
        this.anonymous = anonymous;
        this.commentsEnabled = commentsEnabled;
        this.status = status;
        this.publicAuthorName = publicAuthorName;
    }

    public int getPostId() { return postId; }
    public int getAuthorId() { return authorId; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public Category getCategory() { return category; }
    public boolean isAnonymous() { return anonymous; }
    public boolean isCommentsEnabled() { return commentsEnabled; }
    public PostStatus getStatus() { return status; }
    public String getPublicAuthorName() { return publicAuthorName; }
    public List<Comment> getComments() { return comments; }
    public boolean isLiked() { return liked; }
    public int getLikeCount() { return likeCount; }

    public void setStatus(PostStatus status) { this.status = status; }
    public void setComments(List<Comment> comments) { this.comments = comments; }
    public void setLiked(boolean liked) { this.liked = liked; }
    public void setLikeCount(int likeCount) { this.likeCount = likeCount; }
}
