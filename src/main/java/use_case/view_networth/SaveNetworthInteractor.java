package use_case.view_networth;

import entity.Holding;
import entity.User;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SaveNetworthInteractor implements SaveNetworthInputBoundary {
    private static final int SAVE_PERIOD_MINUTES = 1;

    private final SaveNetworthDataAccessInterface saveNetworthDataAccessObject;
    private final NetworthAccountDataAccessInterface accountDataAccessObject;
    private final NetworthStockPriceDataAccessInterface priceDataAccessObject;
    private final SaveNetworthOutputBoundary saveNetworthPresenter;
    private ScheduledExecutorService scheduler;

    public SaveNetworthInteractor(SaveNetworthDataAccessInterface saveNetworthDataAccessObject,
                                  NetworthAccountDataAccessInterface accountDataAccessObject,
                                  NetworthStockPriceDataAccessInterface priceDataAccessObject,
                                  SaveNetworthOutputBoundary saveNetworthPresenter) {
        this.saveNetworthDataAccessObject = saveNetworthDataAccessObject;
        this.accountDataAccessObject = accountDataAccessObject;
        this.priceDataAccessObject = priceDataAccessObject;
        this.saveNetworthPresenter = saveNetworthPresenter;
    }

    /**
     * Net worth is cash plus the current market value of every holding.
     * Returns empty if any price is unavailable, so a wrong value is never saved.
     */
    private Optional<BigDecimal> calculateNetworth(User user) {
        BigDecimal total = user.getUserCash();
        for (Holding holding : user.getPortfolio().getHoldings()) {
            Optional<BigDecimal> price = priceDataAccessObject.findPrice(holding.symbol());
            if (price == null || price.isEmpty()) {
                return Optional.empty();
            }
            total = total.add(price.get().multiply(BigDecimal.valueOf(holding.quantity())));
        }
        return Optional.of(total);
    }

    /** Runs once per timer tick. Reads the account again so new trades are included. */
    void saveOnce(String userId) {
        try {
            User user = accountDataAccessObject.findById(userId);
            if (user == null) {
                saveNetworthPresenter.prepareFailView("User does not exist. UserId: " + userId);
                return;
            }
            Optional<BigDecimal> networth = calculateNetworth(user);
            if (networth.isEmpty()) {
                saveNetworthPresenter.prepareFailView(
                        "Current prices are unavailable; net worth was not saved.");
                return;
            }
            saveNetworthDataAccessObject.saveNetworth(
                    user.getuserId(), user.getUserName(), LocalTime.now(), networth.get());
            saveNetworthPresenter.prepareSuccessView(
                    new SaveNetworthOutputData(user.getuserId(), user.getUserName(), networth.get()));
        }
        catch (RuntimeException exception) {
            // Catch here: an exception would silently cancel every later scheduled save.
            saveNetworthPresenter.prepareFailView("Net worth could not be saved: " + exception.getMessage());
        }
    }

    @Override
    public synchronized void execute(SaveNetworthInputData saveNetworthInputData) {
        stop();
        String userId = saveNetworthInputData == null ? null : saveNetworthInputData.getUserId();
        if (userId == null || userId.isBlank()) {
            saveNetworthPresenter.prepareFailView("No user is signed in.");
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "networth-saver");
            // A daemon thread never keeps the app running after its window closes.
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleAtFixedRate(() -> saveOnce(userId), 0, SAVE_PERIOD_MINUTES, TimeUnit.MINUTES);
    }

    @Override
    public synchronized void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }
}
// can change later to give user a choice of viewing different time interval data
// if on an actual server we can probably keep this always recording...
