package use_case.login;

import java.math.BigDecimal;

/** Makes sure a user has a trading account (cash, shares and order history). */
public interface TradingAccountDataAccessInterface {
    /** Creates the trading account with the starting cash if it does not exist yet. */
    void ensureAccount(String userId, BigDecimal startingCash);
}
