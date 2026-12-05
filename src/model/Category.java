public enum Category {
    ACADEMICS("Academics"),
    CAMPUS_LIFE("Campus Life"),
    CAREER_OPPORTUNITIES("Career & Opportunities"),
    GENERAL_DISCUSSION("General Discussion");

    private final String displayName;

    Category(String displayName) { this.displayName = displayName; }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
