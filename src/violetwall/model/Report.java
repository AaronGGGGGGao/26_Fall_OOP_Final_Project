package violetwall.model;

/**
 * A student's report about a post, reviewed by an administrator.
 *
 * <p>{@code post} is the reported post. {@code Database.findReportWithPost}
 * fills it in for the detail view; {@code Database.findPendingReports} may
 * leave it {@code null}.
 */
public class Report {
    private final int reportId;
    private final int postId;
    private final int reporterId;
    private final String reason;
    private final ReportStatus status;
    private final Post post;

    public Report(int reportId, int postId, int reporterId, String reason,
                  ReportStatus status, Post post) {
        this.reportId = reportId;
        this.postId = postId;
        this.reporterId = reporterId;
        this.reason = reason;
        this.status = status;
        this.post = post;
    }

    public int getReportId() {
        return reportId;
    }

    public int getPostId() {
        return postId;
    }

    public int getReporterId() {
        return reporterId;
    }

    public String getReason() {
        return reason;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public boolean isPending() {
        return status == ReportStatus.PENDING;
    }

    /** The reported post, or {@code null} if this report was loaded without it. */
    public Post getPost() {
        return post;
    }
}
