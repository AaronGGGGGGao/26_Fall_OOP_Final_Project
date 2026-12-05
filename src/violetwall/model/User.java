package violetwall.model;

/**
 * A local account (Student or Administrator).
 *
 * <p>Built by {@code Database.findAccountByUsername}. After a successful
 * login, DataManager keeps the account as its {@code currentUser}.
 */
public class User {
    private final int userId;
    private final String username;
    private final String passwordHash;
    private final Role role;

    public User(int userId, String username, String passwordHash, Role role) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public int getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    /** The salted hash stored in the database; never the plain password. */
    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public boolean isAdministrator() {
        return role == Role.ADMINISTRATOR;
    }
}
