package use_case.view_networth;

import entity.User;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SaveNetworthInteractor implements SaveNetworthInputBoundary{
    private SaveNetworthDataAccessInterface saveNetworthDataAccessObject;
    private SavePortfolioDataAccessInterface savePortfolioDataAccessObject;
    // timed save of networth, start timer after logged in?

    public SaveNetworthInteractor(SaveNetworthDataAccessInterface saveNetworthDataAccessObject,
                                  SavePortfolioDataAccessInterface savePortfolioDataAccessObject) {
        this.saveNetworthDataAccessObject = saveNetworthDataAccessObject;
        this.savePortfolioDataAccessObject = savePortfolioDataAccessObject;
    }

    private BigDecimal getPortfolioWorth(User user) {
        // Since getHoldings, getTotalValue, is not usable right now, i will create
        // a mock dataset for demo
        Map<String, BigDecimal> stockToPrice = Map.of(
                "A", new BigDecimal("10.0"),
                "B", new BigDecimal("100.0"),
                "C", new BigDecimal("35"),
                "D", new BigDecimal("0.3"),
                "E", new BigDecimal("0.2")
        );
        // TODO change this once I can calculate real total value of portfolio
        return user.getPortfolio().getTotalValue(stockToPrice);
    }

    private void repeatTask(int period, User currentUser) {
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        Runnable saveTask = () -> {
            saveNetworthDataAccessObject.saveNetworth(
                    currentUser.getuserId(),
                    currentUser.getUserName(),
                    currentUser.getPassword(),
                    LocalTime.now(),
                    getPortfolioWorth(currentUser).add(currentUser.getUserCash())
            );
        };

        scheduler.scheduleAtFixedRate(saveTask, 0, period, TimeUnit.MINUTES);
    }

    @Override
    public void execute(SaveNetworthInputData saveNetworthInputData) {

        String userId = saveNetworthInputData.getUserId();
        if (saveNetworthDataAccessObject.getUser(userId) != null) {
            User currentUser = saveNetworthDataAccessObject.getUser(userId);
            currentUser.setPortfolio(savePortfolioDataAccessObject.getPortfolio(userId));
            // TODO saveNetworthDAO will retrieve user's username, password, networth from SQL storage
            // TODO but Portfolio will be acquired in runtime storage
            repeatTask(1, currentUser);
        } else {
            throw new RuntimeException("User does not exist. UserId:" + userId) {
                @Override
                public String getLocalizedMessage() {
                    return "[Database Error] " + getMessage();
                }
            };
        }
    }
}
// can change later to give user a choice of viewing different time interval data
// if on an actual server we can probably keep this always recording...
