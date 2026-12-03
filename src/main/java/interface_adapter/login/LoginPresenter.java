package interface_adapter.login;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNetworth.UserHomeViewModel;
import interface_adapter.signup.SignupViewModel;
import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;

/**
 * The Presenter for the Login Use Case.
 */
public class LoginPresenter implements LoginOutputBoundary {

    private final LoginViewModel loginViewModel;
    private final ViewManagerModel viewManagerModel;

    public LoginPresenter(ViewManagerModel viewManagerModel,
                          LoginViewModel loginViewModel) {
        this.viewManagerModel = viewManagerModel;
        this.loginViewModel = loginViewModel;
    }

    @Override
    public void prepareSuccessView(LoginOutputData response) {
        // On success, clear everything typed into the login form
        // and remember who is logged in.
        final LoginState loginState = new LoginState();
        loginState.setLoggedInUsername(response.getUsername());
        this.loginViewModel.setState(loginState);
        this.loginViewModel.notifyStateChanged();

        // switch to the user home view
        this.viewManagerModel.setState(UserHomeViewModel.VIEW_NAME);
        this.viewManagerModel.notifyViewChanged();

        // and tell the views that the login is complete
        this.loginViewModel.notifyLoginSucceeded();
    }

    @Override
    public void prepareFailView(String error) {
        final LoginState loginState = loginViewModel.getState();
        loginState.setLoginError(error);
        loginViewModel.notifyStateChanged();
    }

    @Override
    public void switchToSignupView() {
        // an old error message should not still be showing the next time the login view opens
        loginViewModel.getState().setLoginError(null);
        loginViewModel.notifyStateChanged();

        viewManagerModel.setState(SignupViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();
    }
}
