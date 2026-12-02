package interface_adapter.login;

/** What the login screen shows; userId is set only after a successful login or sign-up. */
public record LoginState(String errorMessage, String userId, String username) {
    public static LoginState empty() {
        return new LoginState("", null, null);
    }

    public boolean isLoggedIn() {
        return userId != null;
    }
}
