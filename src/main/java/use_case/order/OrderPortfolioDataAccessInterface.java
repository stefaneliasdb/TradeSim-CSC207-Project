package use_case.order;

import entity.Portfolio;

import java.math.BigDecimal;
import java.util.List;

/** What the Buy and Sell Order use cases need to read and update a user's portfolio and cash. */
public interface OrderPortfolioDataAccessInterface {

    /**
     * Checks whether the user has a saved portfolio.
     * @param userName the user to look up
     * @return true if the user has a portfolio
     */
    boolean hasPortfolio(String userName);

    /**
     * Returns the user's portfolio.
     * @param userName the user to look up
     * @return the user's portfolio
     */
    Portfolio getPortfolio(String userName);

    /**
     * Returns the user's cash.
     * @param userName the user to look up
     * @return the user's cash
     */
    BigDecimal getCash(String userName);

    /**
     * Saves the user's holdings, each as symbol, quantity, total purchase cost, first purchase time.
     * @param userName the user
     * @param holdings the user's holdings
     */
    void savePortfolio(String userName, List<List<Object>> holdings);

    /**
     * Saves the user's cash.
     * @param userName the user
     * @param cash the user's cash
     */
    void saveCash(String userName, BigDecimal cash);
}
