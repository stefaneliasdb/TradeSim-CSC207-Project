package use_case.view_networth;

import entity.User;

/** Reads a user's current cash and portfolio so their net worth can be calculated. */
public interface NetworthAccountDataAccessInterface {
    /** Returns the user with up-to-date cash and portfolio, or null if there is no such account. */
    User findById(String userId);
}
