package use_case.view_networth;

import entity.Holding;
import entity.Portfolio;

import java.util.ArrayList;
import java.util.List;

/**
 * Saves a user's portfolio through the SavePortfolioDataAccessInterface.
 *
 * <p>The DAO stores each holding as a list in this order:
 * [symbol, quantity, totalPurchaseCost, firstPurchasedAt].</p>
 */
public class SavePortfolioInteractor implements SavePortfolioInputBoundary {
    private final SavePortfolioDataAccessInterface savePortfolioDataAccessObject;

    public SavePortfolioInteractor(SavePortfolioDataAccessInterface savePortfolioDataAccessObject) {
        this.savePortfolioDataAccessObject = savePortfolioDataAccessObject;
    }

    @Override
    public void execute(SavePortfolioInputData savePortfolioInputData) {
        final String userName = savePortfolioInputData.getUserName();
        final Portfolio portfolio = savePortfolioInputData.getPortfolio();

        if (userName == null || userName.isBlank()) {
            throw new IllegalArgumentException("Username is required to save a portfolio.");
        }
        if (portfolio == null) {
            throw new IllegalArgumentException("Portfolio is required. Username:" + userName);
        }

        final List<List<Object>> holdings = new ArrayList<>();
        for (Holding holding : portfolio.getHoldings()) {
            final List<Object> holdingList = new ArrayList<>();
            holdingList.add(holding.symbol());
            holdingList.add(holding.quantity());
            holdingList.add(holding.totalPurchaseCost());
            holdingList.add(holding.firstPurchasedAt());
            holdings.add(holdingList);
        }

        savePortfolioDataAccessObject.savePortfolio(userName, holdings);
    }
}
