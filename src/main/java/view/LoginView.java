package view;

import interface_adapter.login.LoginController;
import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;
import interface_adapter.login.SignupController;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/** Sign-in screen. A new user fills in the confirm field and clicks Create account. */
public final class LoginView extends JPanel implements PropertyChangeListener {
    private final LoginController loginController;
    private final SignupController signupController;
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JPasswordField repeatPasswordField = new JPasswordField(18);
    private final JButton loginButton = new JButton("Log in");
    private final JButton signupButton = new JButton("Create account");
    private final JLabel errorLabel = new JLabel(" ");

    public LoginView(LoginController loginController, SignupController signupController,
                     LoginViewModel viewModel) {
        this.loginController = Objects.requireNonNull(loginController);
        this.signupController = Objects.requireNonNull(signupController);
        usernameField.setName("loginUsername");
        passwordField.setName("loginPassword");
        repeatPasswordField.setName("loginRepeatPassword");
        loginButton.setName("loginButton");
        signupButton.setName("signupButton");
        errorLabel.setName("loginError");
        buildLayout();
        loginButton.addActionListener(event -> submit(false));
        signupButton.addActionListener(event -> submit(true));
        // Pressing Enter in the password box logs in.
        passwordField.addActionListener(event -> submit(false));
        viewModel.addPropertyChangeListener(this);
    }

    private void buildLayout() {
        setLayout(new GridBagLayout());
        JPanel card = new JPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 225, 232)),
                BorderFactory.createEmptyBorder(24, 28, 24, 28)));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 4, 4, 4);

        JLabel title = new JLabel("TradeSim");
        title.setFont(new Font("SansSerif", Font.BOLD, 26));
        c.gridy = 0;
        card.add(title, c);
        JLabel subtitle = new JLabel("Paper trading with simulated cash. Log in or create an account.");
        subtitle.setForeground(new Color(95, 105, 118));
        c.gridy = 1;
        card.add(subtitle, c);

        c.gridwidth = 1;
        addRow(card, c, 2, "Username", usernameField);
        addRow(card, c, 3, "Password", passwordField);
        addRow(card, c, 4, "Confirm password (new accounts)", repeatPasswordField);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(loginButton);
        buttons.add(javax.swing.Box.createHorizontalStrut(8));
        buttons.add(signupButton);
        c.gridx = 1;
        c.gridy = 5;
        card.add(buttons, c);

        errorLabel.setForeground(new Color(150, 30, 30));
        c.gridx = 0;
        c.gridy = 6;
        c.gridwidth = 2;
        card.add(errorLabel, c);
        add(card);
    }

    private static void addRow(JPanel panel, GridBagConstraints c, int row, String text, JTextField field) {
        JLabel label = new JLabel(text);
        label.setLabelFor(field);
        field.getAccessibleContext().setAccessibleName(text);
        c.gridy = row;
        c.gridx = 0;
        c.fill = GridBagConstraints.NONE;
        panel.add(label, c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
        c.fill = GridBagConstraints.NONE;
    }

    private void submit(boolean creatingAccount) {
        if (!loginButton.isEnabled()) {
            return;
        }
        final String username = usernameField.getText();
        final char[] passwordChars = passwordField.getPassword();
        final char[] repeatChars = repeatPasswordField.getPassword();
        final String password = new String(passwordChars);
        final String repeat = new String(repeatChars);
        Arrays.fill(passwordChars, '\0');
        Arrays.fill(repeatChars, '\0');
        setBusy(true);
        errorLabel.setText(creatingAccount ? "Creating account..." : "Logging in...");
        // Password checks and file access run off the Swing thread so the window stays responsive.
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                if (creatingAccount) {
                    signupController.signup(username, password, repeat);
                }
                else {
                    loginController.login(username, password);
                }
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    errorLabel.setText("Login was interrupted. Please try again.");
                }
                catch (ExecutionException exception) {
                    errorLabel.setText("Login failed unexpectedly. Please try again.");
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        signupButton.setEnabled(!busy);
        usernameField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        repeatPasswordField.setEnabled(!busy);
    }

    /** Clears the form, for example after logging out. */
    public void reset() {
        usernameField.setText("");
        passwordField.setText("");
        repeatPasswordField.setText("");
        errorLabel.setText(" ");
        setBusy(false);
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        if (!"state".equals(event.getPropertyName()) || !(event.getNewValue() instanceof LoginState state)) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            passwordField.setText("");
            repeatPasswordField.setText("");
            if (state.isLoggedIn()) {
                errorLabel.setText(" ");
            }
            else {
                errorLabel.setText(state.errorMessage().isEmpty() ? " " : state.errorMessage());
            }
        });
    }
}
