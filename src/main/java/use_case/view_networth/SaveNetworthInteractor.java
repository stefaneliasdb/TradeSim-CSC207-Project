package use_case.view_networth;

import entity.Holding;
import entity.User;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SaveNetworthInteractor implements SaveNetworthInputBoundary{
    private SaveNetworthDataAccessInterface saveNetworthDataAccessObject;
    private SavePortfolioDataAccessInterface savePortfolioDataAccessObject;
    private NetworthUserDataAccessInterface networthUserDataAccessObject;
    private NetworthStockPriceDataAccessInterface networthStockPriceDataAccessObject;
    private SaveNetworthOutputBoundary saveNetworthPresenter;
    // timed save of networth, start timer after logged in?

    public SaveNetworthInteractor(SaveNetworthDataAccessInterface saveNetworthDataAccessObject,
                                  SavePortfolioDataAccessInterface savePortfolioDataAccessObject,
                                  NetworthUserDataAccessInterface networthUserDataAccessObject,
                                  NetworthStockPriceDataAccessInterface networthStockPriceDataAccessObject,
                                  SaveNetworthOutputBoundary saveNetworthPresenter) {
        this.saveNetworthDataAccessObject = saveNetworthDataAccessObject;
        this.savePortfolioDataAccessObject = savePortfolioDataAccessObject;
        this.networthUserDataAccessObject = networthUserDataAccessObject;
        this.networthStockPriceDataAccessObject = networthStockPriceDataAccessObject;
        this.saveNetworthPresenter = saveNetworthPresenter;
    }

    private BigDecimal getPortfolioWorth(User user) {
        // an empty portfolio is worth nothing
        if (user.getPortfolio() == null || user.getPortfolio().getHoldings().isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Holding holding : user.getPortfolio().getHoldings()) {
            BigDecimal price = networthStockPriceDataAccessObject.findPrice(holding.symbol())
                    .orElseThrow(() -> new RuntimeException("No price for " + holding.symbol()));
            total = total.add(price.multiply(BigDecimal.valueOf(holding.quantity())));
        }
        return total;
    }

    private void repeatTask(int period, User currentUser) {
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        Runnable saveTask = () -> {
            try {
                // trades change the saved portfolio and cash, so load the latest each time
                String userName = currentUser.getUserName();
                currentUser.setPortfolio(savePortfolioDataAccessObject.getPortfolio(userName));
                BigDecimal savedCash = savePortfolioDataAccessObject.getCash(userName);
                currentUser.updateCash(savedCash.subtract(currentUser.getUserCash()));

                BigDecimal networth = getPortfolioWorth(currentUser).add(currentUser.getUserCash());
                saveNetworthDataAccessObject.saveNetworth(
                        currentUser.getUserName(),
                        LocalTime.now(),
                        networth
                );
                saveNetworthPresenter.prepareSuccessView(
                        new SaveNetworthOutputData(currentUser.getUserName(), networth));
            } catch (RuntimeException e) {
                // A scheduled task that throws is stopped without printing anything,
                // so print the error on the console before throwing it again.
                e.printStackTrace();
                throw e;
            }
        };

        scheduler.scheduleAtFixedRate(saveTask, 0, period, TimeUnit.MINUTES);
    }

    @Override
    public void execute(SaveNetworthInputData saveNetworthInputData) {

        String userName = saveNetworthInputData.getUserName();
        User currentUser = networthUserDataAccessObject.get(userName);
        if (currentUser != null) {
            // the first time a user logs in they have no portfolio yet, so give them an empty one
            // and their starting cash
            if (!savePortfolioDataAccessObject.hasPortfolio(userName)) {
                savePortfolioDataAccessObject.savePortfolio(userName, new ArrayList<>());
                savePortfolioDataAccessObject.saveCash(userName, currentUser.getUserCash());
            }
            currentUser.setPortfolio(savePortfolioDataAccessObject.getPortfolio(userName));
            repeatTask(1, currentUser);
        } else {
            throw new RuntimeException("User does not exist. Username:" + userName) {
                @Override
                public String getLocalizedMessage() {
                    return "[Database Error] " + getMessage();
                }
            };
        }
    }
}
