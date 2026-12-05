package violetwall.model;

/**
 * Account roles. Self-registration always creates {@link #STUDENT} accounts;
 * administrator accounts are set up directly in the database.
 */
public enum Role {
    STUDENT,
    ADMINISTRATOR
}
