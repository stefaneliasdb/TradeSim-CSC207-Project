package use_case.view_networth;

import entity.Portfolio;
import entity.User;
import entity.UserFactory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveNetworthInteractorTest {

    /** Keeps portfolios in memory, in the same list format as the real DAO. */
    private static class InMemoryPortfolioDataAccessObject implements SavePortfolioDataAccessInterface {
        final Map<String, List<List<Object>>> saved = new HashMap<>();
        final Map<String, BigDecimal> cash_ = new HashMap<>();

        @Override
        public void saveCash(String userName, BigDecimal cash) {
            cash_.put(userName, cash);
        }

        @Override
        public BigDecimal getCash(String userName) {
            return cash_.get(userName);
        }

        @Override
        public void savePortfolio(String userName, List<List<Object>> holdings) {
            saved.put(userName, holdings);
        }

        @Override
        public boolean hasPortfolio(String userName) {
            return saved.containsKey(userName);
        }

        @Override
        public Portfolio getPortfolio(String userName) {
            final Portfolio portfolio = new Portfolio();
            for (List<Object> holding : saved.get(userName)) {
                final int quantity = (int) holding.get(1);
                portfolio.addShares((String) holding.get(0), quantity,
                        ((BigDecimal) holding.get(2)).divide(BigDecimal.valueOf(quantity)),
                        (Instant) holding.get(3));
            }
            return portfolio;
        }
    }

    /** Records each saved net worth and lets the test wait for the first one. */
    private static class RecordingNetworthDataAccessObject implements SaveNetworthDataAccessInterface {
        final List<BigDecimal> saved = new ArrayList<>();
        final CountDownLatch firstSave = new CountDownLatch(1);

        @Override
        public synchronized void saveNetworth(String userName, LocalDateTime timePeriod, BigDecimal networth) {
            saved.add(networth);
            firstSave.countDown();
        }
    }

    /** Records what the interactor tells the presenter. */
    private static class RecordingPresenter implements SaveNetworthOutputBoundary {
        final List<SaveNetworthOutputData> shown = new ArrayList<>();
        final CountDownLatch firstShown = new CountDownLatch(1);

        @Override
        public synchronized void prepareSuccessView(SaveNetworthOutputData outputData) {
            shown.add(outputData);
            firstShown.countDown();
        }
    }

    private final User harris = new UserFactory().create("Harris", "pw");
    private final NetworthUserDataAccessInterface users =
            userName -> userName.equals("Harris") ? harris : null;
    private final NetworthStockPriceDataAccessInterface prices = symbol -> Optional.ofNullable(
            Map.of("AAPL", new BigDecimal("190.25"), "MSFT", new BigDecimal("420.50")).get(symbol));

    @Test
    void firstLoginGivesTheUserAnEmptyPortfolioWorthZero() throws Exception {
        final InMemoryPortfolioDataAccessObject portfolios = new InMemoryPortfolioDataAccessObject();
        final RecordingNetworthDataAccessObject networth = new RecordingNetworthDataAccessObject();
        final RecordingPresenter presenter = new RecordingPresenter();
        assertFalse(portfolios.hasPortfolio("Harris"));

        new SaveNetworthInteractor(networth, portfolios, users, prices, presenter)
                .execute(new SaveNetworthInputData("Harris"));

        // an empty portfolio was saved for the user
        assertTrue(portfolios.hasPortfolio("Harris"));
        assertTrue(portfolios.saved.get("Harris").isEmpty());
        // and the user's starting cash
        assertEquals(new BigDecimal("10000"), portfolios.cash_.get("Harris"));

        // net worth = cash + 0 for the empty portfolio
        assertTrue(networth.firstSave.await(5, TimeUnit.SECONDS));
        assertEquals(new BigDecimal("10000"), networth.saved.get(0));

        // and the presenter is given the username and that net worth
        assertTrue(presenter.firstShown.await(5, TimeUnit.SECONDS));
        assertEquals("Harris", presenter.shown.get(0).getUserName());
        assertEquals(new BigDecimal("10000"), presenter.shown.get(0).getNetworth());
    }

    @Test
    void anExistingPortfolioIsKeptAndValuedAtCurrentPrices() throws Exception {
        final InMemoryPortfolioDataAccessObject portfolios = new InMemoryPortfolioDataAccessObject();
        final RecordingNetworthDataAccessObject networth = new RecordingNetworthDataAccessObject();
        final RecordingPresenter presenter = new RecordingPresenter();
        final Instant boughtAt = Instant.parse("2026-12-01T15:00:00Z");
        portfolios.savePortfolio("Harris", List.of(
                List.of("AAPL", 2, new BigDecimal("300.00"), boughtAt),
                List.of("MSFT", 3, new BigDecimal("300.00"), boughtAt)));
        portfolios.saveCash("Harris", new BigDecimal("10000"));

        new SaveNetworthInteractor(networth, portfolios, users, prices, presenter)
                .execute(new SaveNetworthInputData("Harris"));

        // the saved portfolio was not replaced by an empty one
        assertEquals(2, portfolios.saved.get("Harris").size());
        // 10000 cash + 2 x 190.25 + 3 x 420.50
        assertTrue(networth.firstSave.await(5, TimeUnit.SECONDS));
        assertEquals(0, new BigDecimal("11642.00").compareTo(networth.saved.get(0)));
    }

    @Test
    void networthUsesTheUsersSavedCash() throws Exception {
        final InMemoryPortfolioDataAccessObject portfolios = new InMemoryPortfolioDataAccessObject();
        final RecordingNetworthDataAccessObject networth = new RecordingNetworthDataAccessObject();
        final RecordingPresenter presenter = new RecordingPresenter();
        portfolios.savePortfolio("Harris", List.of());
        // the user has spent some cash, e.g. on a trade
        portfolios.saveCash("Harris", new BigDecimal("9619.50"));

        new SaveNetworthInteractor(networth, portfolios, users, prices, presenter)
                .execute(new SaveNetworthInputData("Harris"));

        assertTrue(networth.firstSave.await(5, TimeUnit.SECONDS));
        assertEquals(new BigDecimal("9619.50"), networth.saved.get(0));
        // the saved cash is used directly; the user object is not changed
        assertEquals(new BigDecimal("10000"), harris.getUserCash());
        assertNull(harris.getPortfolio());
    }

    @Test
    void unknownUserThrows() {
        final SaveNetworthInteractor interactor = new SaveNetworthInteractor(
                new RecordingNetworthDataAccessObject(), new InMemoryPortfolioDataAccessObject(),
                users, prices, new RecordingPresenter());

        assertThrows(RuntimeException.class,
                () -> interactor.execute(new SaveNetworthInputData("Nobody")));
    }
}
