package data_access;

import data_access.order.FileOrderAccountStore;
import data_access.order.OrderAccountData;
import entity.Holding;
import entity.Order;
import entity.OrderType;
import entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TradingAccountDataAccessObjectTest {
    private static final Instant FIRST = Instant.parse("2026-11-02T15:00:00Z");

    @TempDir
    Path directory;

    private FileOrderAccountStore store() {
        return new FileOrderAccountStore(directory.resolve("accounts.json"));
    }

    private static Optional<User> alice(String userId) {
        return "alice".equals(userId) ? Optional.of(new User("alice", "Alice", "hash")) : Optional.empty();
    }

    private static Order order(String id, OrderType type, String symbol, int quantity, String price, int minute) {
        return new Order(id, "alice", symbol, type, quantity, new BigDecimal(price), FIRST.plusSeconds(60L * minute));
    }

    @Test
    void portfolioIsRebuiltFromTradesWithCostAndFirstPurchaseTime() {
        FileOrderAccountStore store = store();
        store.create("alice", new OrderAccountData(new BigDecimal("8890.00"), Map.of("AAPL", 3, "MSFT", 1),
                List.of(order("1", OrderType.BUY, "AAPL", 4, "100", 0),
                        order("2", OrderType.BUY, "MSFT", 1, "300", 1),
                        order("3", OrderType.SELL, "AAPL", 2, "110", 2),
                        order("4", OrderType.BUY, "AAPL", 1, "120", 3))));

        User user = new TradingAccountDataAccessObject(store, TradingAccountDataAccessObjectTest::alice)
                .findById("alice");

        assertEquals(0, new BigDecimal("8890.00").compareTo(user.getUserCash()));
        assertEquals("Alice", user.getUserName());
        Map<String, Holding> holdings = new java.util.HashMap<>();
        user.getPortfolio().getHoldings().forEach(holding -> holdings.put(holding.symbol(), holding));
        assertEquals(3, holdings.get("AAPL").quantity());
        // 4 bought for 400, half sold (cost 200 left), then 1 more for 120.
        assertEquals(0, new BigDecimal("320").compareTo(holdings.get("AAPL").totalPurchaseCost()));
        assertEquals(FIRST, holdings.get("AAPL").firstPurchasedAt());
        assertEquals(1, holdings.get("MSFT").quantity());
        assertEquals(4, user.getPortfolio().getOrderHistory().size());
    }

    @Test
    void ensureAccountCreatesStartingCashOnceAndKeepsExistingAccounts() {
        FileOrderAccountStore store = store();
        TradingAccountDataAccessObject accounts =
                new TradingAccountDataAccessObject(store, TradingAccountDataAccessObjectTest::alice);

        accounts.ensureAccount("alice", new BigDecimal("10000"));
        store.update("alice", current -> Optional.of(
                new OrderAccountData(new BigDecimal("5"), current.holdings(), current.history())));
        accounts.ensureAccount("alice", new BigDecimal("10000"));

        assertEquals(new BigDecimal("5"), store.find("alice").orElseThrow().cash());
        assertEquals(0, new BigDecimal("5").compareTo(accounts.findById("alice").getUserCash()));
    }

    @Test
    void missingUserOrAccountGivesNull() {
        FileOrderAccountStore store = store();
        store.create("bob", new OrderAccountData(BigDecimal.TEN, Map.of(), List.of()));
        TradingAccountDataAccessObject accounts =
                new TradingAccountDataAccessObject(store, TradingAccountDataAccessObjectTest::alice);

        assertNull(accounts.findById("alice"));
        assertNull(accounts.findById("bob"));
        assertNull(accounts.findById(" "));
    }

    @Test
    void sharesThatDoNotMatchTheHistoryAreReported() {
        FileOrderAccountStore store = store();
        store.create("alice", new OrderAccountData(BigDecimal.TEN, Map.of("AAPL", 5),
                List.of(order("1", OrderType.BUY, "AAPL", 4, "100", 0))));

        assertThrows(IllegalStateException.class, () -> new TradingAccountDataAccessObject(
                store, TradingAccountDataAccessObjectTest::alice).findById("alice"));
    }
}
