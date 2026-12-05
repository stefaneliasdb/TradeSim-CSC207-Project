package data_access;

import entity.Holding;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SavePortfolioDataAccessObjectTest {
    private static final Instant NOW = Instant.parse("2026-12-01T23:50:00Z");

    private SavePortfolioDataAccessObject newUser(String userName, String cash) {
        final SavePortfolioDataAccessObject dao = new SavePortfolioDataAccessObject();
        dao.savePortfolio(userName, new ArrayList<>());
        dao.saveCash(userName, new BigDecimal(cash));
        return dao;
    }

    @Test
    void cashIsSavedAndReadBack() {
        final SavePortfolioDataAccessObject dao = newUser("Harris", "10000");

        assertEquals(new BigDecimal("10000"), dao.getCash("Harris"));
        dao.saveCash("Harris", new BigDecimal("123.45"));
        assertEquals(new BigDecimal("123.45"), dao.getCash("Harris"));
    }

    @Test
    void portfolioIsSavedAndReadBack() {
        final SavePortfolioDataAccessObject dao = newUser("Harris", "10000");
        final List<List<Object>> holdings = new ArrayList<>();
        holdings.add(List.of("AAPL", 2, new BigDecimal("380.50"), NOW));

        dao.savePortfolio("Harris", holdings);

        final List<Holding> saved = dao.getPortfolio("Harris").getHoldings();
        assertEquals(1, saved.size());
        assertEquals("AAPL", saved.get(0).symbol());
        assertEquals(2, saved.get(0).quantity());
        assertEquals(0, new BigDecimal("380.50").compareTo(saved.get(0).totalPurchaseCost()));
        assertEquals(NOW, saved.get(0).firstPurchasedAt());
    }

    @Test
    void onlyUsersWithASavedPortfolioHaveOne() {
        final SavePortfolioDataAccessObject dao = newUser("Harris", "10000");

        assertTrue(dao.hasPortfolio("Harris"));
        assertFalse(dao.hasPortfolio("Nobody"));
    }

    @Test
    void usersHaveTheirOwnPortfolioAndCash() {
        final SavePortfolioDataAccessObject dao = newUser("Harris", "10000");
        dao.savePortfolio("Jonathan", new ArrayList<>());
        dao.saveCash("Jonathan", new BigDecimal("10000"));
        final List<List<Object>> holdings = new ArrayList<>();
        holdings.add(List.of("AAPL", 2, new BigDecimal("380.50"), NOW));

        dao.savePortfolio("Harris", holdings);
        dao.saveCash("Harris", new BigDecimal("9619.50"));

        assertTrue(dao.getPortfolio("Jonathan").getHoldings().isEmpty());
        assertEquals(new BigDecimal("10000"), dao.getCash("Jonathan"));
    }
}
