package use_case.view_networth;

import entity.User;

/**
 * What the Save Net Worth Use Case needs to know about users.
 */
public interface NetworthUserDataAccessInterface {

    /**
     * Returns the user with the given username.
     * @param userName the username to look up
     * @return the user with the given username, or null if there is no such user
     */
    User get(String userName);
}
