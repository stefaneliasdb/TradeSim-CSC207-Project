package use_case.login;

/** Entry contract for the log-in use case. */
public interface LoginInputBoundary {
    void execute(LoginInputData input);
}
