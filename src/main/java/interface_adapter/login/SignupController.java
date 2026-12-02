package interface_adapter.login;

import use_case.login.SignupInputBoundary;
import use_case.login.SignupInputData;

import java.util.Objects;

public final class SignupController {
    private final SignupInputBoundary interactor;

    public SignupController(SignupInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    public void signup(String username, String password, String repeatPassword) {
        interactor.execute(new SignupInputData(username, password, repeatPassword));
    }
}
