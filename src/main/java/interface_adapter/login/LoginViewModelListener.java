package interface_adapter.login;

public interface LoginViewModelListener {

    /**
     * The login state was updated.
     */
    void stateChanged();

    /**
     * A user has just logged in. The logged-in user's username is in the login state.
     */
    void loginSucceeded();

}
