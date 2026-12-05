package data_access;

import entity.Order;
import entity.OrderType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderAccountDataAccessObjectTest {
    private static final Instant NOW = Instant.parse("2026-12-01T23:50:00Z");

    private static Order order(String id, String user) {
        return new Order(id, user, "AAPL", OrderType.BUY, 1, new BigDecimal("100"), NOW);
    }

    @Test
    void ordersAreKeptOldestFirst() {
        final OrderAccountDataAccessObject dao = new OrderAccountDataAccessObject();

        dao.saveOrder(order("o1", "Harris"));
        dao.saveOrder(order("o2", "Harris"));

        assertEquals(List.of("o1", "o2"),
                dao.getOrderHistory("Harris").stream().map(Order::getOrderID).toList());
    }

    @Test
    void usersHaveTheirOwnOrderHistory() {
        final OrderAccountDataAccessObject dao = new OrderAccountDataAccessObject();

        dao.saveOrder(order("o1", "Harris"));

        assertTrue(dao.getOrderHistory("Jonathan").isEmpty());
        assertEquals(1, dao.getOrderHistory("Harris").size());
    }

    @Test
    void changingTheReturnedListDoesNotChangeTheSavedHistory() {
        final OrderAccountDataAccessObject dao = new OrderAccountDataAccessObject();
        dao.saveOrder(order("o1", "Harris"));

        dao.getOrderHistory("Harris").clear();

        assertEquals(1, dao.getOrderHistory("Harris").size());
    }
}
