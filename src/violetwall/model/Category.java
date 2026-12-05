package violetwall.model;

/**
 * The four discussion categories.
 *
 * <p>Each category has a fixed id, because HomePanel and
 * {@code DataManager.getPosts(int)} identify categories by number, and
 * {@link #ALL_CATEGORIES_ID} (0) means the unfiltered home feed.
 * Store categories with {@link #name()} and read them back with
 * {@link #valueOf(String)}; use {@link #getDisplayName()} for on-screen text.
 */
public enum Category {
    ACADEMICS(1, "Academics"),
    CAMPUS_LIFE(2, "Campus Life"),
    CAREER_OPPORTUNITIES(3, "Career & Opportunities"),
    GENERAL_DISCUSSION(4, "General Discussion");

    /** Category id meaning "all categories" (the unfiltered home feed). */
    public static final int ALL_CATEGORIES_ID = 0;

    private final int id;
    private final String displayName;

    Category(int id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public int getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the category with this id, or {@code null} for
     * {@link #ALL_CATEGORIES_ID} or an unknown id.
     */
    public static Category fromId(int id) {
        for (Category category : values()) {
            if (category.id == id) {
                return category;
            }
        }
        return null;
    }
}
