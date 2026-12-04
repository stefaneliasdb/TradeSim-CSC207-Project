package view;

import data_access.InMemoryUserDataAccessObject;
import entity.UserFactory;
import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNetworth.SaveNetworthController;
import interface_adapter.ViewNetworth.UserHomeViewModel;
import interface_adapter.ViewNetworth.ViewNetworthController;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupPresenter;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.switch_view.SwitchViewController;
import interface_adapter.switch_view.SwitchViewPresenter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.login.LoginInteractor;
import use_case.signup.SignupInteractor;
import use_case.switch_view.SwitchViewInteractor;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Drives the real login, signup and user home views through the real controllers,
 * interactors and presenters. Only the database and the two net worth use cases are
 * replaced: the users are kept in memory, and the net worth interactors just record
 * the user id they were given.
 */
class LoginFlowTest {
    private InMemoryUserDataAccessObject userRepository;
    private ViewManagerModel viewManagerModel;
    private LoginViewModel loginViewModel;
    private LoginView loginView;
    private SignupView signupView;
    private UserHomeView userHomeView;
    private List<String> savedNetworthUsernames;
    private List<String> viewedNetworthUsernames;

    @BeforeEach
    void buildViews() throws Exception {
        onEdt(() -> {
            userRepository = new InMemoryUserDataAccessObject();
            savedNetworthUsernames = new ArrayList<>();
            viewedNetworthUsernames = new ArrayList<>();
            final UserFactory userFactory = new UserFactory();

            viewManagerModel = new ViewManagerModel();
            loginViewModel = new LoginViewModel();
            final SignupViewModel signupViewModel = new SignupViewModel();

            loginView = new LoginView(loginViewModel);
            signupView = new SignupView(signupViewModel);
            userHomeView = new UserHomeView(new UserHomeViewModel(), loginViewModel);

            signupView.setSignupController(new SignupController(new SignupInteractor(
                    userRepository,
                    new SignupPresenter(viewManagerModel, signupViewModel, loginViewModel),
                    userFactory)));
            loginView.setLoginController(new LoginController(new LoginInteractor(
                    userRepository,
                    new LoginPresenter(viewManagerModel, loginViewModel))));
            loginView.setSaveNetworthController(new SaveNetworthController(
                    inputData -> savedNetworthUsernames.add(inputData.getUserName())));
            userHomeView.setController(new ViewNetworthController(
                    inputData -> viewedNetworthUsernames.add(inputData.getUserName())));
            final SwitchViewController switchViewController = new SwitchViewController(
                    new SwitchViewInteractor(new SwitchViewPresenter(viewManagerModel)));
            loginView.setSwitchViewController(switchViewController);
            signupView.setSwitchViewController(switchViewController);
            userHomeView.setSwitchViewController(switchViewController);

            viewManagerModel.setState(LoginViewModel.VIEW_NAME);
            viewManagerModel.notifyViewChanged();
        });
    }

    @Test
    void registerButtonOpensTheSignupView() throws Exception {
        onEdt(() -> {
            assertEquals("Register", buttonText(loginView, "toSignup"));

            click(loginView, "toSignup");

            assertEquals(SignupViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
        });
    }

    @Test
    void signingUpSavesTheUserAndReturnsToTheLoginView() throws Exception {
        onEdt(() -> {
            click(loginView, "toSignup");

            signUp("Paul", "password", "password");

            assertEquals(LoginViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
            assertTrue(userRepository.existsByName("Paul"));
            assertEquals("password", userRepository.get("Paul").getPassword());
            // the new username is filled in on the login form, and the signup form is emptied
            assertEquals("Paul", text(loginView, "loginUsername"));
            assertEquals("", text(signupView, "signupUsername"));
            assertEquals("", text(signupView, "signupPassword"));
            assertEquals("", text(signupView, "signupRepeatPassword"));
            // signing up does not log the user in
            assertNull(loginViewModel.getState().getLoggedInUsername());
            assertTrue(savedNetworthUsernames.isEmpty());
        });
    }

    @Test
    void loggingInGoesToUserHomeAndStartsSavingNetworthForThatUser() throws Exception {
        onEdt(() -> {
            signUp("Paul", "password", "password");

            logIn("Paul", "password");

            assertEquals(UserHomeViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
            assertEquals("Paul", loginViewModel.getState().getLoggedInUsername());
            // the login view started the save net worth use case, once, for Paul
            assertEquals(List.of("Paul"), savedNetworthUsernames);
            // the password does not stay in the login form
            assertEquals("", text(loginView, "loginPassword"));
        });
    }

    @Test
    void viewNetworthButtonUsesTheLoggedInUsername() throws Exception {
        onEdt(() -> {
            signUp("Paul", "password", "password");
            signUp("Jonathan", "abc", "abc");

            logIn("Jonathan", "abc");
            buttonWithText(userHomeView, "View Net Worth History").doClick();

            assertEquals(List.of("Jonathan"), savedNetworthUsernames);
            assertEquals(List.of("Jonathan"), viewedNetworthUsernames);
        });
    }

    @Test
    void wrongPasswordShowsAnErrorAndStaysOnTheLoginView() throws Exception {
        onEdt(() -> {
            signUp("Paul", "password", "password");

            logIn("Paul", "wrong");

            assertEquals(LoginViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
            assertEquals("Incorrect password for \"Paul\".", text(loginView, "loginError"));
            assertNull(loginViewModel.getState().getLoggedInUsername());
            assertTrue(savedNetworthUsernames.isEmpty());

            // trying again with the right password works and clears the error
            logIn("Paul", "password");

            assertEquals(UserHomeViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
            assertEquals(" ", text(loginView, "loginError"));
            assertEquals(1, savedNetworthUsernames.size());
        });
    }

    @Test
    void unknownUserShowsAnErrorAndStaysOnTheLoginView() throws Exception {
        onEdt(() -> {
            logIn("Nobody", "password");

            assertEquals(LoginViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
            assertEquals("Nobody: Account does not exist.", text(loginView, "loginError"));
            assertTrue(savedNetworthUsernames.isEmpty());
        });
    }

    @Test
    void signupProblemsAreShownAndNothingIsSaved() throws Exception {
        onEdt(() -> {
            click(loginView, "toSignup");

            signUp("Paul", "password", "different");
            assertEquals("Passwords don't match.", text(signupView, "signupError"));
            assertEquals(SignupViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
            assertFalse(userRepository.existsByName("Paul"));

            // fixing the mistake signs the user up
            signUp("Paul", "password", "password");
            assertEquals(LoginViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
            assertTrue(userRepository.existsByName("Paul"));

            // the same username cannot be taken twice
            click(loginView, "toSignup");
            signUp("Paul", "other", "other");
            assertEquals("Username is already taken.", text(signupView, "signupError"));
            assertEquals(SignupViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
            assertEquals("password", userRepository.get("Paul").getPassword());

            // leaving the signup view clears its error message
            click(signupView, "toLogin");
            assertEquals(LoginViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
            assertEquals(" ", text(signupView, "signupError"));

            // and leaving the login view clears the login error message
            logIn("Paul", "wrong");
            assertEquals("Incorrect password for \"Paul\".", text(loginView, "loginError"));
            click(loginView, "toSignup");
            assertEquals(" ", text(loginView, "loginError"));
        });
    }

    private void signUp(String username, String password, String repeatPassword) {
        type(signupView, "signupUsername", username);
        type(signupView, "signupPassword", password);
        type(signupView, "signupRepeatPassword", repeatPassword);
        click(signupView, "signUp");
    }

    private void logIn(String username, String password) {
        type(loginView, "loginUsername", username);
        type(loginView, "loginPassword", password);
        click(loginView, "logIn");
    }

    private static String buttonText(Container view, String name) {
        return ((AbstractButton) named(view, name)).getText();
    }

    private static void type(Container view, String name, String value) {
        ((JTextField) named(view, name)).setText(value);
    }

    private static void click(Container view, String name) {
        ((AbstractButton) named(view, name)).doClick();
    }

    private static String text(Container view, String name) {
        final Component component = named(view, name);
        if (component instanceof JPasswordField) {
            return new String(((JPasswordField) component).getPassword());
        }
        if (component instanceof JTextField) {
            return ((JTextField) component).getText();
        }
        return ((JLabel) component).getText();
    }

    private static Component named(Container root, String name) {
        final Component found = find(root, name);
        assertNotNull(found, "No component named " + name);
        return found;
    }

    private static Component find(Container root, String name) {
        for (Component child : root.getComponents()) {
            if (name.equals(child.getName())) {
                return child;
            }
            if (child instanceof Container) {
                final Component found = find((Container) child, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JButton buttonWithText(Container root, String text) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton && text.equals(((JButton) child).getText())) {
                return (JButton) child;
            }
            if (child instanceof Container) {
                final JButton found = buttonWithText((Container) child, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void onEdt(Runnable action) throws Exception {
        final Throwable[] failure = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                action.run();
            }
            catch (Throwable throwable) {
                failure[0] = throwable;
            }
        });
        if (failure[0] instanceof Error) {
            throw (Error) failure[0];
        }
        if (failure[0] instanceof Exception) {
            throw (Exception) failure[0];
        }
    }
}
