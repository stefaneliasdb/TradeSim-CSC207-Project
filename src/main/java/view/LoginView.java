package view;

import interface_adapter.ViewNetworth.SaveNetworthController;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;
import interface_adapter.login.LoginViewModelListener;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.switch_view.SwitchViewController;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * The View for when the user is logging into the program.
 */
public class LoginView extends JPanel implements LoginViewModelListener {

    private final LoginViewModel loginViewModel;

    private final JTextField usernameInputField = new JTextField(15);
    private final JPasswordField passwordInputField = new JPasswordField(15);
    private final JLabel loginErrorField = new JLabel(" ");

    private final JButton logIn;
    private final JButton toSignup;
    private LoginController loginController = null;
    private SaveNetworthController saveNetworthController = null;
    private SwitchViewController switchViewController = null;

    public LoginView(LoginViewModel loginViewModel) {

        this.loginViewModel = loginViewModel;
        this.loginViewModel.addListener(this);

        final JLabel title = new JLabel(LoginViewModel.TITLE_LABEL);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        final LabelTextPanel usernameInfo = new LabelTextPanel(
                new JLabel(LoginViewModel.USERNAME_LABEL), usernameInputField);
        final LabelTextPanel passwordInfo = new LabelTextPanel(
                new JLabel(LoginViewModel.PASSWORD_LABEL), passwordInputField);

        loginErrorField.setForeground(Color.RED);
        loginErrorField.setAlignmentX(Component.CENTER_ALIGNMENT);

        final JPanel buttons = new JPanel();
        logIn = new JButton(LoginViewModel.LOGIN_BUTTON_LABEL);
        buttons.add(logIn);
        toSignup = new JButton(LoginViewModel.TO_SIGNUP_BUTTON_LABEL);
        buttons.add(toSignup);

        final ActionListener logInListener = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evt) {
                final LoginState currentState = loginViewModel.getState();

                loginController.execute(
                        currentState.getUsername(),
                        currentState.getPassword()
                );
            }
        };
        logIn.addActionListener(logInListener);
        // pressing Enter in the password field also logs in
        passwordInputField.addActionListener(logInListener);

        toSignup.addActionListener(
                new ActionListener() {
                    @Override
                    public void actionPerformed(ActionEvent evt) {
                        // an old error message should not still be showing the next time this view opens
                        loginViewModel.getState().setLoginError(null);
                        loginViewModel.notifyStateChanged();

                        switchViewController.execute(SignupViewModel.VIEW_NAME);
                    }
                }
        );

        addUsernameListener();
        addPasswordListener();

        // component names let the tests find the fields and buttons
        usernameInputField.setName("loginUsername");
        passwordInputField.setName("loginPassword");
        loginErrorField.setName("loginError");
        logIn.setName("logIn");
        toSignup.setName("toSignup");

        final JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(title);
        form.add(usernameInfo);
        form.add(passwordInfo);
        form.add(loginErrorField);
        form.add(buttons);

        // GridBagLayout keeps the form centered in the window
        this.setLayout(new GridBagLayout());
        this.add(form);
    }

    private void addUsernameListener() {
        usernameInputField.getDocument().addDocumentListener(new DocumentListener() {

            private void documentListenerHelper() {
                final LoginState currentState = loginViewModel.getState();
                currentState.setUsername(usernameInputField.getText());
                loginViewModel.setState(currentState);
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                documentListenerHelper();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                documentListenerHelper();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                documentListenerHelper();
            }
        });
    }

    private void addPasswordListener() {
        passwordInputField.getDocument().addDocumentListener(new DocumentListener() {

            private void documentListenerHelper() {
                final LoginState currentState = loginViewModel.getState();
                currentState.setPassword(new String(passwordInputField.getPassword()));
                loginViewModel.setState(currentState);
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                documentListenerHelper();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                documentListenerHelper();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                documentListenerHelper();
            }
        });
    }

    @Override
    public void stateChanged() {
        final LoginState state = loginViewModel.getState();
        final String error = state.getLoginError();
        setFields(state);
        // a single space keeps the label's height when there is no error to show
        loginErrorField.setText(error == null ? " " : error);
    }

    /**
     * The login is complete: start saving the net worth of the user who just logged in, by their username.
     */
    @Override
    public void loginSucceeded() {
        if (saveNetworthController != null) {
            saveNetworthController.execute(loginViewModel.getState().getLoggedInUsername());
        }
    }

    private void setFields(LoginState state) {
        final String username = state.getUsername();
        final String password = state.getPassword();
        usernameInputField.setText(username);
        passwordInputField.setText(password);
    }

    public void setLoginController(LoginController loginController) {
        this.loginController = loginController;
    }

    public void setSaveNetworthController(SaveNetworthController saveNetworthController) {
        this.saveNetworthController = saveNetworthController;
    }

    public void setSwitchViewController(SwitchViewController switchViewController) {
        this.switchViewController = switchViewController;
    }
}
