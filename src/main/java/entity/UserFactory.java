package entity;

/**
 * Factory for creating User objects.
 */
public class UserFactory {

    /**
     * Creates a user. Users are identified by their username.
     * @param userName the unique username
     * @param password the password
     * @return the user
     */
    public User create(String userName, String password) {
        return new User(userName, password);
    }
}
