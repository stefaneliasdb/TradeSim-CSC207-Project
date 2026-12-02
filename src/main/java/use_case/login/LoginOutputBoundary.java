package use_case.login;

/** Result contract for the log-in use case. */
public interface LoginOutputBoundary {
    void prepareSuccessView(LoginOutputData output);

    void prepareFailView(String errorMessage);
}
