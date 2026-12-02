package entity;

import java.util.UUID;

/**
 * Factory for creating User objects.
 */
public class UserFactory {

    /**
     * Creates a brand new user and gives them a new unique user id.
     * @param userName the username
     * @param password the password
     * @return the new user
     */
    public User create(String userName, String password) {
        return create(UUID.randomUUID().toString(), userName, password);
    }

    /**
     * Re-creates a user who already has a user id (for example one loaded from storage).
     * @param userId the user id that was assigned when the user signed up
     * @param userName the username
     * @param password the password
     * @return the user
     */
    public User create(String userId, String userName, String password) {
        return new UserWithKnownId(userId, userName, password);
    }

    /**
     * A User whose id is given instead of generated.
     *
     * <p>User makes up a new id every time one is constructed, so a user loaded from
     * the database would get a different id on every run. This subclass reports the
     * id that was stored at signup instead. If User gets a constructor that accepts
     * a user id, this class can be deleted and that constructor used directly.</p>
     */
    private static final class UserWithKnownId extends User {
        private final String knownUserId;

        UserWithKnownId(String knownUserId, String userName, String password) {
            super(userName, password);
            this.knownUserId = knownUserId;
        }

        @Override
        public String getuserId() {
            return knownUserId;
        }
    }
}
