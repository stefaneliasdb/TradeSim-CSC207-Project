package use_case.login;

/** Result contract for the create-account use case. A new account is signed in right away. */
public interface SignupOutputBoundary {
    void prepareSuccessView(LoginOutputData output);

    void prepareFailView(String errorMessage);
}
