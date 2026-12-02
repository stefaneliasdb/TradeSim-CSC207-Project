package use_case.login;

/** Entry contract for the create-account use case. */
public interface SignupInputBoundary {
    void execute(SignupInputData input);
}
