package use_case.login;

import entity.User;

import java.util.Objects;
import java.util.Optional;

/** Checks a username and password and opens that user's trading account. */
public final class LoginInteractor implements LoginInputBoundary {
    static final String WRONG_CREDENTIALS = "Incorrect username or password.";
    static final String SERVICE_UNAVAILABLE = "Accounts are unavailable right now. Please try again.";

    private final UserAccountDataAccessInterface users;
    private final TradingAccountDataAccessInterface tradingAccounts;
    private final PasswordHasher hasher;
    private final LoginOutputBoundary output;

    public LoginInteractor(UserAccountDataAccessInterface users,
                           TradingAccountDataAccessInterface tradingAccounts,
                           PasswordHasher hasher, LoginOutputBoundary output) {
        this.users = Objects.requireNonNull(users);
        this.tradingAccounts = Objects.requireNonNull(tradingAccounts);
        this.hasher = Objects.requireNonNull(hasher);
        this.output = Objects.requireNonNull(output);
    }

    @Override
    public void execute(LoginInputData input) {
        if (input == null || input.username() == null || input.username().isBlank()
                || input.password() == null || input.password().isEmpty()) {
            output.prepareFailView("Enter your username and password.");
            return;
        }
        final User user;
        try {
            Optional<User> found = users.findByName(input.username().strip());
            if (found.isEmpty() || !hasher.matches(input.password(), found.get().getPassword())) {
                output.prepareFailView(WRONG_CREDENTIALS);
                return;
            }
            user = found.get();
            // A new user starts with the default cash held by the User entity.
            tradingAccounts.ensureAccount(user.getuserId(), user.getUserCash());
        }
        catch (RuntimeException exception) {
            output.prepareFailView(SERVICE_UNAVAILABLE);
            return;
        }
        output.prepareSuccessView(new LoginOutputData(user.getuserId(), user.getUserName()));
    }
}
