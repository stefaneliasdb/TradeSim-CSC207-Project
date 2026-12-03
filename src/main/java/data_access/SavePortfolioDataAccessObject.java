package data_access;

import entity.Holding;
import entity.Order;
import entity.OrderType;
import entity.Portfolio;
import use_case.order.OrderAccountGateway;
import use_case.order.OrderAccountSnapshot;
import use_case.view_networth.SavePortfolioDataAccessInterface;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

//in-memory save only
// The user's portfolio and cash. Buy and sell orders change them through OrderAccountGateway,
// and the net worth use case reads them through SavePortfolioDataAccessInterface.
public class SavePortfolioDataAccessObject implements SavePortfolioDataAccessInterface,
                                                      OrderAccountGateway {

    private Map<String, List<List<Object>>> userToPortfolio = new HashMap<String, List<List<Object>>>();
    private Map<String, BigDecimal> userToCash = new HashMap<String, BigDecimal>();
    private Map<String, List<Order>> userToOrderHistory = new HashMap<String, List<Order>>();

    private List<Object> saveHoldings(String userName, String symbol, int quantity, BigDecimal totalPurchaseCost,
                         Instant firstPurchasedAt) {
        List<Object> portfolioList = new ArrayList<Object>();
        portfolioList.add(symbol);
        portfolioList.add(quantity);
        portfolioList.add(totalPurchaseCost);
        portfolioList.add(firstPurchasedAt);
        return portfolioList;
    }

    @Override
    public synchronized void savePortfolio(String userName, List<List<Object>> holdings) {
        List<List<Object>> totalHoldings = new ArrayList<List<Object>>();
        for (List<Object> l : holdings) {
            totalHoldings.add(
            saveHoldings(userName, (String) l.get(0), (int) l.get(1), (BigDecimal) l.get(2),
                    (Instant) l.get(3))
            );
        }
        userToPortfolio.put(userName, totalHoldings);
    }


    @Override
    public synchronized void saveCash(String userName, BigDecimal cash) {
        userToCash.put(userName, cash);
    }

    @Override
    public synchronized BigDecimal getCash(String userName) {
        BigDecimal cash = userToCash.get(userName);
        if (cash == null) {
            throw new RuntimeException("No cash has been saved for username: " + userName);
        }
        return cash;
    }

    @Override
    public synchronized boolean hasPortfolio(String userName) {
        return userToPortfolio.containsKey(userName);
    }

    @Override
    public synchronized Portfolio getPortfolio(String userName) {
        Portfolio portfolio = new Portfolio();
        List<List<Object>> portfolioList = userToPortfolio.get(userName);
        if (portfolioList == null) {
            throw new RuntimeException("No portfolio has been saved for username: " + userName);
        }
        for (List<Object> holding : portfolioList) {
             portfolio.addShares(
                     (String) holding.get(0),
                     (int) holding.get(1),
                     ((BigDecimal) holding.get(2)).divide(new BigDecimal((int) holding.get(1)), 2, RoundingMode.HALF_UP),
                     (Instant) holding.get(3));
        }
        return portfolio;
    }

    public synchronized List<Order> getOrderHistory(String userName) {
        return new ArrayList<Order>(userToOrderHistory.getOrDefault(userName, new ArrayList<Order>()));
    }

    @Override
    public synchronized Optional<OrderAccountSnapshot> findAccount(String userName, String symbol) {
        if (!hasPortfolio(userName)) {
            return Optional.empty();
        }
        return Optional.of(new OrderAccountSnapshot(getCash(userName),
                getPortfolio(userName).getQuantity(symbol)));
    }

    @Override
    public synchronized boolean commitTrade(Order order, OrderAccountSnapshot expected,
                                            OrderAccountSnapshot updated) {
        String userName = order.getUserID();
        if (!hasPortfolio(userName)) {
            return false;
        }
        // the account must not have changed since the order read it
        Portfolio portfolio = getPortfolio(userName);
        if (getCash(userName).compareTo(expected.cash()) != 0
                || portfolio.getQuantity(order.getSymbol()) != expected.quantity()) {
            return false;
        }

        if (order.getType() == OrderType.BUY) {
            portfolio.addShares(order.getSymbol(), order.getQuantity(),
                    order.getExecutionPrice(), order.getExecutedAt());
        } else {
            portfolio.removeShares(order.getSymbol(), order.getQuantity());
        }

        List<List<Object>> holdings = new ArrayList<List<Object>>();
        for (Holding holding : portfolio.getHoldings()) {
            holdings.add(saveHoldings(userName, holding.symbol(), holding.quantity(),
                    holding.totalPurchaseCost(), holding.firstPurchasedAt()));
        }
        savePortfolio(userName, holdings);
        saveCash(userName, updated.cash());
        userToOrderHistory.computeIfAbsent(userName, name -> new ArrayList<Order>()).add(order);
        return true;
    }
}
