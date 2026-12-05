package data_access;

import entity.Holding;
import entity.Portfolio;
import use_case.view_networth.SavePortfolioDataAccessInterface;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

//in-memory save only
public class SavePortfolioDataAccessObject implements SavePortfolioDataAccessInterface {

    private Map<String, List<List<Object>>> userToPortfolio = new HashMap<String, List<List<Object>>>();
    private Map<String, BigDecimal> userToCash = new HashMap<String, BigDecimal>();

    private static List<Object> holdingRow(String symbol, int quantity, BigDecimal totalPurchaseCost,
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
                    holdingRow((String) l.get(0), (int) l.get(1), (BigDecimal) l.get(2),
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

    synchronized Optional<PortfolioSnapshot> findSnapshot(String userName) {
        final List<List<Object>> rows = userToPortfolio.get(userName);
        if (rows == null) {
            return Optional.empty();
        }
        final List<Holding> holdings = new ArrayList<>();
        for (List<Object> row : rows) {
            holdings.add(new Holding((String) row.get(0), (int) row.get(1),
                    (BigDecimal) row.get(2), (Instant) row.get(3)));
        }
        return Optional.of(new PortfolioSnapshot(getCash(userName), holdings));
    }

    synchronized void saveHoldings(String userName, List<Holding> holdings) {
        savePortfolio(userName, toHoldingRows(holdings));
    }

    /** Restores the saved state directly so recovery does not repeat a failed save. */
    synchronized void restoreSnapshot(String userName, PortfolioSnapshot snapshot) {
        userToPortfolio.put(userName, toHoldingRows(snapshot.holdings()));
        userToCash.put(userName, snapshot.cash());
    }

    private static List<List<Object>> toHoldingRows(List<Holding> holdings) {
        final List<List<Object>> rows = new ArrayList<>();
        for (Holding holding : holdings) {
            rows.add(holdingRow(holding.symbol(), holding.quantity(),
                    holding.totalPurchaseCost(), holding.firstPurchasedAt()));
        }
        return rows;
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

    record PortfolioSnapshot(BigDecimal cash, List<Holding> holdings) {
        PortfolioSnapshot {
            Objects.requireNonNull(cash);
            holdings = List.copyOf(holdings);
        }
    }
}
