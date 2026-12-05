package violetwall.model;

/**
 * Lifecycle of a post. Only {@link #ACTIVE} posts are visible to students.
 * A post is never erased: its author marks it {@link #DELETED}, or an
 * administrator marks it {@link #REMOVED}, and the record stays stored.
 */
public enum PostStatus {
    ACTIVE,
    DELETED,
    REMOVED
}
