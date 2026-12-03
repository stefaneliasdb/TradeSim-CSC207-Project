package data_access;

import entity.Holding;
import entity.Order;
import entity.OrderType;
import org.junit.jupiter.api.Test;
import use_case.order.OrderAccountSnapshot;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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

    private static Order order(String id, String user, OrderType type, int quantity, String price) {
        return new Order(id, user, "AAPL", type, quantity, new BigDecimal(price), NOW);
    }

    @Test
    void cashIsSavedAndReadBack() {
        final SavePortfolioDataAccessObject dao = newUser("Harris", "10000");

        assertEquals(new BigDecimal("10000"), dao.getCash("Harris"));
        dao.saveCash("Harris", new BigDecimal("123.45"));
        assertEquals(new BigDecimal("123.45"), dao.getCash("Harris"));
    }

    @Test
    void ordersSeeTheUsersCashAndShares() {
        final SavePortfolioDataAccessObject dao = newUser("Harris", "10000");

        assertEquals(Optional.of(new OrderAccountSnapshot(new BigDecimal("10000"), 0)),
                dao.findAccount("Harris", "AAPL"));
        assertEquals(Optional.empty(), dao.findAccount("Nobody", "AAPL"));
    }

    @Test
    void buyingAddsSharesToThePortfolioAndTakesCash() {
        final SavePortfolioDataAccessObject dao = newUser("Harris", "10000");

        assertTrue(dao.commitTrade(order("o1", "Harris", OrderType.BUY, 2, "190.25"),
                new OrderAccountSnapshot(new BigDecimal("10000"), 0),
                new OrderAccountSnapshot(new BigDecimal("9619.50"), 2)));

        final List<Holding> holdings = dao.getPortfolio("Harris").getHoldings();
        assertEquals(1, holdings.size());
        assertEquals("AAPL", holdings.get(0).symbol());
        assertEquals(2, holdings.get(0).quantity());
        assertEquals(0, new BigDecimal("380.50").compareTo(holdings.get(0).totalPurchaseCost()));
        assertEquals(new BigDecimal("9619.50"), dao.getCash("Harris"));
        assertEquals(List.of("o1"), dao.getOrderHistory("Harris").stream().map(Order::getOrderID).toList());
    }

    @Test
    void sellingRemovesSharesAndAddsCash() {
        final SavePortfolioDataAccessObject dao = newUser("Harris", "10000");
        dao.commitTrade(order("o1", "Harris", OrderType.BUY, 2, "190.25"),
                new OrderAccountSnapshot(new BigDecimal("10000"), 0),
                new OrderAccountSnapshot(new BigDecimal("9619.50"), 2));

        assertTrue(dao.commitTrade(order("o2", "Harris", OrderType.SELL, 2, "200.00"),
                new OrderAccountSnapshot(new BigDecimal("9619.50"), 2),
                new OrderAccountSnapshot(new BigDecimal("10019.50"), 0)));

        assertTrue(dao.getPortfolio("Harris").getHoldings().isEmpty());
        assertEquals(new BigDecimal("10019.50"), dao.getCash("Harris"));
        assertEquals(2, dao.getOrderHistory("Harris").size());
    }

    @Test
    void aTradeIsRejectedIfTheAccountChangedSinceItWasRead() {
        final SavePortfolioDataAccessObject dao = newUser("Harris", "10000");

        // the order expected 5000 cash, but the user has 10000
        assertFalse(dao.commitTrade(order("o1", "Harris", OrderType.BUY, 1, "100"),
                new OrderAccountSnapshot(new BigDecimal("5000"), 0),
                new OrderAccountSnapshot(new BigDecimal("4900"), 1)));

        assertTrue(dao.getPortfolio("Harris").getHoldings().isEmpty());
        assertEquals(new BigDecimal("10000"), dao.getCash("Harris"));
        assertTrue(dao.getOrderHistory("Harris").isEmpty());
    }

    @Test
    void usersHaveTheirOwnPortfolioAndCash() {
        final SavePortfolioDataAccessObject dao = newUser("Harris", "10000");
        dao.savePortfolio("Jonathan", new ArrayList<>());
        dao.saveCash("Jonathan", new BigDecimal("10000"));

        dao.commitTrade(order("o1", "Harris", OrderType.BUY, 2, "190.25"),
                new OrderAccountSnapshot(new BigDecimal("10000"), 0),
                new OrderAccountSnapshot(new BigDecimal("9619.50"), 2));

        assertTrue(dao.getPortfolio("Jonathan").getHoldings().isEmpty());
        assertEquals(new BigDecimal("10000"), dao.getCash("Jonathan"));
        assertTrue(dao.getOrderHistory("Jonathan").isEmpty());
    }
}
