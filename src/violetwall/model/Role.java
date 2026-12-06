package violetwall.model;

/**
 * Account roles. Self-registration always creates {@link #STUDENT} accounts;
 * the app creates the built-in {@link #ADMINISTRATOR} accounts on launch if
 * they are missing (see the README for their logins).
 */
public enum Role {
    STUDENT,
    ADMINISTRATOR
}
