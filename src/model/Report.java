public class Report {
    private int reportId;
    private int postId;
    private int reporterId;
    private String reason;
    private ReportStatus status;
    private Post post;

    public Report(int reportId, int postId, int reporterId, String reason, ReportStatus status, Post post) {
        this.reportId = reportId;
        this.postId = postId;
        this.reporterId = reporterId;
        this.reason = reason;
        this.status = status;
        this.post = post;
    }

    public int getReportId() { return reportId; }
    public int getPostId() { return postId; }
    public int getReporterId() { return reporterId; }
    public String getReason() { return reason; }
    public ReportStatus getStatus() { return status; }
    public Post getPost() { return post; }

    public void setStatus(ReportStatus status) { this.status = status; }
    public void setPost(Post post) { this.post = post; }
}
