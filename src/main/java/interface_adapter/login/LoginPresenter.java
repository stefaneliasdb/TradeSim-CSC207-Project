package interface_adapter.login;

import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;
import use_case.login.SignupOutputBoundary;

import java.util.Objects;

/** Shows login and sign-up results; both sign the user in when they succeed. */
public final class LoginPresenter implements LoginOutputBoundary, SignupOutputBoundary {
    private final LoginViewModel viewModel;

    public LoginPresenter(LoginViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(LoginOutputData output) {
        viewModel.setState(new LoginState("", output.userId(), output.username()));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setState(new LoginState(errorMessage, null, null));
    }
}
