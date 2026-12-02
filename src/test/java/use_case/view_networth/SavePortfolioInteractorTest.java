package use_case.view_networth;

import entity.Portfolio;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SavePortfolioInteractorTest {

    /**
     * Records what the interactor hands to the DAO.
     */
    private static class RecordingPortfolioDataAccessObject implements SavePortfolioDataAccessInterface {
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
            throw new UnsupportedOperationException("not used by the save portfolio use case");
        }
    }

    @Test
    void savesEveryHoldingInTheOrderTheDaoExpects() {
        final RecordingPortfolioDataAccessObject dao = new RecordingPortfolioDataAccessObject();
        final Instant boughtAt = Instant.parse("2026-12-01T15:00:00Z");
        final Portfolio portfolio = new Portfolio();
        portfolio.addShares("AAPL", 2, new BigDecimal("150.00"), boughtAt);
        portfolio.addShares("MSFT", 1, new BigDecimal("400.00"), boughtAt);

        new SavePortfolioInteractor(dao).execute(new SavePortfolioInputData("Harris", portfolio));

        final List<List<Object>> holdings = new ArrayList<>(dao.saved.get("Harris"));
        holdings.sort(Comparator.comparing(h -> (String) h.get(0)));
        assertEquals(2, holdings.size());
        assertEquals(List.of("AAPL", 2, new BigDecimal("300.00"), boughtAt), holdings.get(0));
        assertEquals(List.of("MSFT", 1, new BigDecimal("400.00"), boughtAt), holdings.get(1));
    }

    @Test
    void anEmptyPortfolioIsSavedAsNoHoldings() {
        final RecordingPortfolioDataAccessObject dao = new RecordingPortfolioDataAccessObject();

        new SavePortfolioInteractor(dao).execute(new SavePortfolioInputData("Harris", new Portfolio()));

        assertTrue(dao.saved.containsKey("Harris"));
        assertTrue(dao.saved.get("Harris").isEmpty());
    }

    @Test
    void portfoliosAreSavedUnderTheirOwnUsername() {
        final RecordingPortfolioDataAccessObject dao = new RecordingPortfolioDataAccessObject();
        final Instant boughtAt = Instant.parse("2026-12-01T15:00:00Z");
        final Portfolio first = new Portfolio();
        first.addShares("AAPL", 1, new BigDecimal("150.00"), boughtAt);
        final Portfolio second = new Portfolio();
        second.addShares("TSLA", 3, new BigDecimal("200.00"), boughtAt);

        final SavePortfolioInteractor interactor = new SavePortfolioInteractor(dao);
        interactor.execute(new SavePortfolioInputData("Harris", first));
        interactor.execute(new SavePortfolioInputData("Jonathan", second));

        assertEquals("AAPL", dao.saved.get("Harris").get(0).get(0));
        assertEquals("TSLA", dao.saved.get("Jonathan").get(0).get(0));
    }

    @Test
    void missingUsernameOrPortfolioThrows() {
        final RecordingPortfolioDataAccessObject dao = new RecordingPortfolioDataAccessObject();
        final SavePortfolioInteractor interactor = new SavePortfolioInteractor(dao);

        assertThrows(IllegalArgumentException.class,
                () -> interactor.execute(new SavePortfolioInputData(null, new Portfolio())));
        assertThrows(IllegalArgumentException.class,
                () -> interactor.execute(new SavePortfolioInputData(" ", new Portfolio())));
        assertThrows(IllegalArgumentException.class,
                () -> interactor.execute(new SavePortfolioInputData("Harris", null)));
        assertTrue(dao.saved.isEmpty());
    }
}
