package use_case.login;

/** Details typed when creating a new account. */
public record SignupInputData(String username, String password, String repeatPassword) {
}
