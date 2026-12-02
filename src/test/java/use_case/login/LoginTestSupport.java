package use_case.login;

import entity.User;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** In-memory fakes shared by the login and sign-up tests. */
final class LoginTestSupport {
    private LoginTestSupport() {
    }

    static final class Users implements UserAccountDataAccessInterface {
        final Map<String, User> byId = new HashMap<>();
        boolean fail;

        @Override
        public boolean existsByName(String username) {
            check();
            return byId.containsKey(username.strip().toLowerCase(Locale.ROOT));
        }

        @Override
        public Optional<User> findByName(String username) {
            check();
            return Optional.ofNullable(byId.get(username.strip().toLowerCase(Locale.ROOT)));
        }

        @Override
        public boolean create(User user) {
            check();
            return byId.putIfAbsent(user.getuserId(), user) == null;
        }

        private void check() {
            if (fail) {
                throw new IllegalStateException("storage offline");
            }
        }
    }

    static final class Accounts implements TradingAccountDataAccessInterface {
        final Map<String, BigDecimal> created = new HashMap<>();

        @Override
        public void ensureAccount(String userId, BigDecimal startingCash) {
            created.putIfAbsent(userId, startingCash);
        }
    }

    /** Readable fake hash; the real PBKDF2 hasher has its own tests. */
    static final class Hasher implements PasswordHasher {
        @Override
        public String hash(String password) {
            return "hashed:" + password;
        }

        @Override
        public boolean matches(String password, String storedHash) {
            return ("hashed:" + password).equals(storedHash);
        }
    }

    static final class Results implements LoginOutputBoundary, SignupOutputBoundary {
        final List<LoginOutputData> successes = new ArrayList<>();
        final List<String> failures = new ArrayList<>();

        @Override
        public void prepareSuccessView(LoginOutputData output) {
            successes.add(output);
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failures.add(errorMessage);
        }
    }
}
