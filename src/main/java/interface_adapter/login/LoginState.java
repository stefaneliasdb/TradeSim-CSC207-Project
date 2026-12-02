package interface_adapter.login;

/**
 * The state for the Login View Model.
 *
 * <p>username, password and loginError describe what is typed into the login form.
 * loggedInUserId and loggedInUsername describe the user who is currently logged in;
 * they are null until a login succeeds.</p>
 */
public class LoginState {
    private String username = "";
    private String password = "";
    private String loginError;
    private String loggedInUserId;
    private String loggedInUsername;

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getLoginError() {
        return loginError;
    }

    public String getLoggedInUserId() {
        return loggedInUserId;
    }

    public String getLoggedInUsername() {
        return loggedInUsername;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setLoginError(String loginError) {
        this.loginError = loginError;
    }

    public void setLoggedInUserId(String loggedInUserId) {
        this.loggedInUserId = loggedInUserId;
    }

    public void setLoggedInUsername(String loggedInUsername) {
        this.loggedInUsername = loggedInUsername;
    }

}
