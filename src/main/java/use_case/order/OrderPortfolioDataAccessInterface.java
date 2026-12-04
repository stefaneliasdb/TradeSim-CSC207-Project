package use_case.order;

import entity.Order;
import entity.Portfolio;

import java.math.BigDecimal;
import java.util.Optional;

/** Reads a trading account and commits the outcome of a Buy or Sell use case. */
public interface OrderPortfolioDataAccessInterface {
    Optional<OrderAccountSnapshot> findAccount(String userName);

    /**
     * Saves the portfolio, cash and order together. Returns false if the account no longer
     * matches the expected snapshot. If a write throws, restores the data saved before the trade.
     */
    boolean commitTrade(Order order, OrderAccountSnapshot expected,
                        Portfolio updatedPortfolio, BigDecimal updatedCash);
}
