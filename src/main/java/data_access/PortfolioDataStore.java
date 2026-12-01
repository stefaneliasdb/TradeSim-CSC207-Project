package data_access;

import entity.User;
import use_case.portfolio_summary.PortfolioSummaryUserDataAccessInterface;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class PortfolioDataStore implements PortfolioSummaryUserDataAccessInterface {
    private final Map<String, User> users = new HashMap<>();

    public PortfolioDataStore() {
    }

    @Override
    public Optional<User> findById(String userID) {
        return Optional.ofNullable(users.get(userID));
    }

    public void saveUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User is required.");
        }
        users.put(user.getuserId(), user);
    }
}
