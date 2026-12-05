package violetwall.model;

/** A report starts {@link #PENDING} and becomes {@link #PROCESSED} once an administrator reviews it. */
public enum ReportStatus {
    PENDING,
    PROCESSED
}
