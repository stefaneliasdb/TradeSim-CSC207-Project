package interface_adapter.login;

import use_case.login.LoginInputBoundary;
import use_case.login.LoginInputData;

import java.util.Objects;

public final class LoginController {
    private final LoginInputBoundary interactor;

    public LoginController(LoginInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    public void login(String username, String password) {
        interactor.execute(new LoginInputData(username, password));
    }
}
