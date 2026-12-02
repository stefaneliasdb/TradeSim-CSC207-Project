package data_access;

import data_access.order.OrderAccountData;
import data_access.order.OrderAccountStore;
import entity.Holding;
import entity.Order;
import entity.OrderType;
import entity.Portfolio;
import entity.User;
import use_case.login.TradingAccountDataAccessInterface;
import use_case.portfolio_summary.PortfolioSummaryUserDataAccessInterface;
import use_case.view_networth.NetworthAccountDataAccessInterface;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Joins a stored user to their trading account, which the buy and sell use cases update.
 *
 * <p>The account keeps cash, share counts and every executed order. The Portfolio entity also
 * needs purchase cost and first purchase time, so it is rebuilt by replaying the order history.
 * That way the portfolio summary and net worth always match the trades that were really made.
 */
public final class TradingAccountDataAccessObject implements TradingAccountDataAccessInterface,
        PortfolioSummaryUserDataAccessInterface, NetworthAccountDataAccessInterface {
    private final OrderAccountStore accounts;
    private final Function<String, Optional<User>> usersById;

    /**
     * @param accounts the trading account store shared with the buy and sell use cases
     * @param usersById finds a stored user by ID, for example {@code FileUserDataAccessObject::findById}
     */
    public TradingAccountDataAccessObject(OrderAccountStore accounts,
                                          Function<String, Optional<User>> usersById) {
        this.accounts = Objects.requireNonNull(accounts);
        this.usersById = Objects.requireNonNull(usersById);
    }

    @Override
    public void ensureAccount(String userId, BigDecimal startingCash) {
        // create() never replaces an existing account, so cash and history are kept.
        accounts.create(userId, new OrderAccountData(startingCash, Map.of(), List.of()));
    }

    /** Returns the user with current cash and portfolio, or null if the user or account is missing. */
    @Override
    public User findById(String userID) {
        if (userID == null || userID.isBlank()) {
            return null;
        }
        Optional<User> stored = usersById.apply(userID);
        Optional<OrderAccountData> account = accounts.find(userID);
        if (stored.isEmpty() || account.isEmpty()) {
            return null;
        }
        User user = stored.get();
        // A new User starts with the default cash, so add the difference to reach the stored cash.
        user.updateCash(account.get().cash().subtract(user.getUserCash()));
        user.setPortfolio(rebuildPortfolio(account.get()));
        return user;
    }

    static Portfolio rebuildPortfolio(OrderAccountData account) {
        Portfolio portfolio = new Portfolio();
        for (Order order : account.history()) {
            if (order.getType() == OrderType.BUY) {
                portfolio.addShares(order.getSymbol(), order.getQuantity(),
                        order.getExecutionPrice(), order.getExecutedAt());
            }
            else {
                portfolio.removeShares(order.getSymbol(), order.getQuantity());
            }
            portfolio.addOrder(order);
        }
        Map<String, Integer> replayed = new HashMap<>();
        for (Holding holding : portfolio.getHoldings()) {
            replayed.put(holding.symbol(), holding.quantity());
        }
        if (!replayed.equals(account.holdings())) {
            throw new IllegalStateException(describeMismatch(replayed, account.holdings()));
        }
        return portfolio;
    }

    private static String describeMismatch(Map<String, Integer> replayed, Map<String, Integer> stored) {
        for (Entry<String, Integer> entry : stored.entrySet()) {
            if (!entry.getValue().equals(replayed.get(entry.getKey()))) {
                return "Saved shares of " + entry.getKey() + " do not match the order history.";
            }
        }
        return "Saved shares do not match the order history.";
    }
}
