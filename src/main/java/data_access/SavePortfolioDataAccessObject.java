package data_access;

import entity.Portfolio;
import use_case.view_networth.SavePortfolioDataAccessInterface;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//in-memory save only
public class SavePortfolioDataAccessObject implements SavePortfolioDataAccessInterface {

    private Map<String, List<List<Object>>> userToPortfolio = new HashMap<String, List<List<Object>>>();

    private List<Object> saveHoldings(String userId, String symbol, int quantity, BigDecimal totalPurchaseCost,
                         Instant firstPurchasedAt) {
        List<Object> portfolioList = new ArrayList<Object>();
        portfolioList.add(symbol);
        portfolioList.add(quantity);
        portfolioList.add(totalPurchaseCost);
        portfolioList.add(firstPurchasedAt);
        return portfolioList;
    }

    @Override
    public void savePortfolio(String userId, List<List<Object>> holdings) {
        List<List<Object>> totalHoldings = new ArrayList<List<Object>>();
        for (List<Object> l : holdings) {
            totalHoldings.add(
            saveHoldings(userId, (String) l.get(0), (int) l.get(1), (BigDecimal) l.get(2),
                    (Instant) l.get(3))
            );
        }
        userToPortfolio.put(userId, totalHoldings);
    }


    public Portfolio getPortfolio(String userId) {
        Portfolio portfolio = new Portfolio();
        List<List<Object>> portfolioList = userToPortfolio.get(userId);
        for (List<Object> holding : portfolioList) {
             portfolio.addShares(
                     (String) holding.get(0),
                     (int) holding.get(1),
                     ((BigDecimal) holding.get(2)).divide(new BigDecimal((int) holding.get(1)), 2),
                     (Instant) holding.get(4));
        }
        return portfolio;
    }
}
