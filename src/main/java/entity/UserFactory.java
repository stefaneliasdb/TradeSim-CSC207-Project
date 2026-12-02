package entity;

/**
 * Factory for creating User objects.
 */
public class UserFactory {

    /**
     * Creates a user. Users are identified by their username, so the username
     * is also used as the user id for the parts of the program that ask for one.
     * @param userName the unique username
     * @param password the password
     * @return the user
     */
    public User create(String userName, String password) {
        return new User(userName, userName, password);
    }
}
