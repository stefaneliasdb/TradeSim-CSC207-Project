package use_case.login;

import entity.User;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/** Creates a new user with a trading account and signs them in. */
public final class SignupInteractor implements SignupInputBoundary {
    static final int MIN_PASSWORD_LENGTH = 6;
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_.-]{3,20}");

    private final UserAccountDataAccessInterface users;
    private final TradingAccountDataAccessInterface tradingAccounts;
    private final PasswordHasher hasher;
    private final SignupOutputBoundary output;

    public SignupInteractor(UserAccountDataAccessInterface users,
                            TradingAccountDataAccessInterface tradingAccounts,
                            PasswordHasher hasher, SignupOutputBoundary output) {
        this.users = Objects.requireNonNull(users);
        this.tradingAccounts = Objects.requireNonNull(tradingAccounts);
        this.hasher = Objects.requireNonNull(hasher);
        this.output = Objects.requireNonNull(output);
    }

    @Override
    public void execute(SignupInputData input) {
        if (input == null || input.username() == null || input.password() == null) {
            output.prepareFailView("Enter a username and password.");
            return;
        }
        final String username = input.username().strip();
        if (!USERNAME.matcher(username).matches()) {
            output.prepareFailView("Username must be 3 to 20 letters, digits, dots, dashes or underscores.");
            return;
        }
        if (input.password().length() < MIN_PASSWORD_LENGTH) {
            output.prepareFailView("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
            return;
        }
        if (!input.password().equals(input.repeatPassword())) {
            output.prepareFailView("Passwords do not match.");
            return;
        }
        final User user;
        try {
            if (users.existsByName(username)) {
                output.prepareFailView("That username is already taken.");
                return;
            }
            // The lower-case username is a stable ID, so "Alice" and "alice" are the same account.
            user = new User(username.toLowerCase(Locale.ROOT), username, hasher.hash(input.password()));
            if (!users.create(user)) {
                output.prepareFailView("That username is already taken.");
                return;
            }
            tradingAccounts.ensureAccount(user.getuserId(), user.getUserCash());
        }
        catch (RuntimeException exception) {
            output.prepareFailView(LoginInteractor.SERVICE_UNAVAILABLE);
            return;
        }
        output.prepareSuccessView(new LoginOutputData(user.getuserId(), user.getUserName()));
    }
}
