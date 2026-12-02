package use_case.login;

import entity.User;

import java.util.Optional;

/** Stored user accounts, looked up by username without regard to letter case. */
public interface UserAccountDataAccessInterface {
    boolean existsByName(String username);

    Optional<User> findByName(String username);

    /**
     * Saves a new user.
     *
     * @return false if a user with the same ID or username already exists; nothing is changed then
     */
    boolean create(User user);
}
