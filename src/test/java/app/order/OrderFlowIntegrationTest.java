package app.order;

import data_access.OrderAccountDataAccessObject;
import data_access.OrderTradeDataAccessObject;
import data_access.SavePortfolioDataAccessObject;
import data_access.order.StockOrderQuoteAdapter;
import entity.Holding;
import entity.Order;
import entity.OrderType;
import entity.Stock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import use_case.order.OrderOutputData;
import use_case.order.OrderStatus;
import use_case.order.PlaceOrderInputData;
import use_case.order.buy.BuyOrderInteractor;
import use_case.order.sell.SellOrderInteractor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderFlowIntegrationTest {

    private static SavePortfolioDataAccessObject accountWithMsft(String cash, Instant boughtAt) {
        final SavePortfolioDataAccessObject portfolios = new SavePortfolioDataAccessObject();
        final List<List<Object>> holdings = new ArrayList<>();
        holdings.add(List.of("MSFT", 2, new BigDecimal("10"), boughtAt));
        portfolios.savePortfolio("Alice", holdings);
        portfolios.saveCash("Alice", new BigDecimal(cash));
        return portfolios;
    }

    @Test
    void buyThenSellUsesCurrentMarketQuoteAndSavesTheWholeTrade() {
        final Instant boughtAt = Instant.parse("2026-11-23T15:30:00Z");
        final Instant soldAt = boughtAt.plusSeconds(60);
        final SavePortfolioDataAccessObject portfolios = accountWithMsft("1000.00", boughtAt.minusSeconds(60));
        final OrderAccountDataAccessObject orders = new OrderAccountDataAccessObject();
        final OrderTradeDataAccessObject accounts = new OrderTradeDataAccessObject(portfolios, orders);
        final Stock apple = new Stock("AAPL", "Apple", "USD", new BigDecimal("10.125"));
        final StockOrderQuoteAdapter quotes = new StockOrderQuoteAdapter(symbol ->
                "AAPL".equals(symbol) ? Optional.of(apple) : Optional.empty(), "USD");
        final List<OrderOutputData> results = new ArrayList<>();

        new BuyOrderInteractor(quotes, accounts, results::add, Clock.fixed(boughtAt, ZoneOffset.UTC))
                .execute(new PlaceOrderInputData(" Alice ", " aapl ", 3));

        assertEquals(new BigDecimal("969.625"), portfolios.getCash("Alice"));
        assertEquals(3, portfolios.getPortfolio("Alice").getQuantity("AAPL"));
        assertEquals(2, portfolios.getPortfolio("Alice").getQuantity("MSFT"));
        apple.updatePrice(new BigDecimal("12.225"));
        new SellOrderInteractor(quotes, accounts, results::add, Clock.fixed(soldAt, ZoneOffset.UTC))
                .execute(new PlaceOrderInputData("Alice", "AAPL", 1));

        assertEquals(new BigDecimal("981.850"), portfolios.getCash("Alice"));
        assertEquals(2, portfolios.getPortfolio("Alice").getQuantity("AAPL"));
        assertEquals(2, portfolios.getPortfolio("Alice").getQuantity("MSFT"));
        final List<Order> history = orders.getOrderHistory("Alice");
        assertEquals(2, history.size());
        final Order buy = history.get(0);
        final Order sell = history.get(1);
        assertEquals(OrderType.BUY, buy.getType());
        assertEquals(3, buy.getQuantity());
        assertEquals(new BigDecimal("10.125"), buy.getExecutionPrice());
        assertEquals(boughtAt, buy.getExecutedAt());
        assertEquals(OrderType.SELL, sell.getType());
        assertEquals(1, sell.getQuantity());
        assertEquals(new BigDecimal("12.225"), sell.getExecutionPrice());
        assertEquals(soldAt, sell.getExecutedAt());
        assertNotEquals(buy.getOrderID(), sell.getOrderID());
        assertEquals(List.of(OrderStatus.FILLED, OrderStatus.FILLED),
                results.stream().map(OrderOutputData::getStatus).toList());
        assertEquals(buy.getOrderID(), results.get(0).getOrderID());
        assertEquals(sell.getOrderID(), results.get(1).getOrderID());
        assertEquals(new BigDecimal("30.375"), results.get(0).getTotalValue());
        assertEquals(new BigDecimal("12.225"), results.get(1).getTotalValue());
    }

    @Test
    void rejectedTradeLeavesCashHoldingsAndHistoryUntouched() {
        final Instant now = Instant.parse("2026-11-23T15:30:00Z");
        final SavePortfolioDataAccessObject portfolios = accountWithMsft("1.00", now.minusSeconds(60));
        final OrderAccountDataAccessObject orders = new OrderAccountDataAccessObject();
        final OrderTradeDataAccessObject accounts = new OrderTradeDataAccessObject(portfolios, orders);
        final StockOrderQuoteAdapter quotes = new StockOrderQuoteAdapter(symbol ->
                Optional.of(new Stock(symbol, "Apple", "USD", new BigDecimal("10.125"))), "USD");
        final List<OrderOutputData> results = new ArrayList<>();

        new BuyOrderInteractor(quotes, accounts, results::add, Clock.fixed(now, ZoneOffset.UTC))
                .execute(new PlaceOrderInputData("Alice", "AAPL", 3));

        assertEquals(1, results.size());
        assertEquals(OrderStatus.INSUFFICIENT_CASH, results.getFirst().getStatus());
        assertFalse(results.getFirst().isSuccess());
        assertEquals(new BigDecimal("1.00"), portfolios.getCash("Alice"));
        assertEquals(0, portfolios.getPortfolio("Alice").getQuantity("AAPL"));
        assertEquals(2, portfolios.getPortfolio("Alice").getQuantity("MSFT"));
        assertTrue(orders.getOrderHistory("Alice").isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"BUY, HOLDINGS", "SELL, HOLDINGS", "BUY, CASH", "SELL, CASH", "BUY, ORDER", "SELL, ORDER"})
    void failureAfterAWriteRestoresThePreviousAccount(OrderType type, FailedSave failedSave) {
        final Instant now = Instant.parse("2026-11-23T15:30:00Z");
        final Instant earlier = now.minusSeconds(60);
        final BigDecimal startingCash = new BigDecimal("1000.00");
        final LateFailingPortfolio portfolios = new LateFailingPortfolio();
        final LateFailingOrderHistory orders = new LateFailingOrderHistory();
        final OrderTradeDataAccessObject accounts = new OrderTradeDataAccessObject(portfolios, orders);
        portfolios.savePortfolio("Alice", List.of(
                List.of("AAPL", 2, new BigDecimal("20.125"), earlier),
                List.of("MSFT", 3, new BigDecimal("30.375"), earlier)));
        portfolios.saveCash("Alice", startingCash);
        final Order existingOrder = new Order("earlier", "Alice", "AAPL", OrderType.BUY,
                2, new BigDecimal("10.00"), earlier);
        orders.saveOrder(existingOrder);
        final Set<Holding> startingHoldings = Set.of(
                new Holding("AAPL", 2, new BigDecimal("20.125"), earlier),
                new Holding("MSFT", 3, new BigDecimal("30.375"), earlier));
        assertEquals(startingHoldings, Set.copyOf(accounts.findAccount("Alice").orElseThrow().holdings()));

        portfolios.failAfter = failedSave;
        orders.failAfterOrderSave = failedSave == FailedSave.ORDER;
        final StockOrderQuoteAdapter quotes = new StockOrderQuoteAdapter(symbol ->
                Optional.of(new Stock(symbol, "Apple", "USD", new BigDecimal("10.125"))), "USD");
        final List<OrderOutputData> results = new ArrayList<>();
        final PlaceOrderInputData input = new PlaceOrderInputData("Alice", "AAPL", 1);
        final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

        if (type == OrderType.BUY) {
            new BuyOrderInteractor(quotes, accounts, results::add, clock).execute(input);
        }
        else {
            new SellOrderInteractor(quotes, accounts, results::add, clock).execute(input);
        }

        assertTrue(portfolios.failureTriggered || orders.failureTriggered);
        assertEquals(List.of(OrderStatus.SERVICE_UNAVAILABLE),
                results.stream().map(OrderOutputData::getStatus).toList());
        assertEquals(startingCash, portfolios.getCash("Alice"));
        assertEquals(startingHoldings, Set.copyOf(accounts.findAccount("Alice").orElseThrow().holdings()));
        assertEquals(List.of(existingOrder), orders.getOrderHistory("Alice"));
    }

    @Test
    void tradeWithStaleHoldingsPreservesANewerHoldingChange() {
        final Instant now = Instant.parse("2026-11-23T15:30:00Z");
        final Instant earlier = now.minusSeconds(60);
        final SavePortfolioDataAccessObject portfolios = accountWithMsft("1000.00", earlier);
        final OrderAccountDataAccessObject orders = new OrderAccountDataAccessObject();
        final OrderTradeDataAccessObject accounts = new OrderTradeDataAccessObject(portfolios, orders);
        final List<OrderOutputData> results = new ArrayList<>();
        final StockOrderQuoteAdapter quotes = new StockOrderQuoteAdapter(symbol -> {
            portfolios.savePortfolio("Alice", List.of(List.of("MSFT", 3, new BigDecimal("15"), earlier)));
            return Optional.of(new Stock(symbol, "Apple", "USD", new BigDecimal("10.125")));
        }, "USD");

        new BuyOrderInteractor(quotes, accounts, results::add, Clock.fixed(now, ZoneOffset.UTC))
                .execute(new PlaceOrderInputData("Alice", "AAPL", 1));

        assertEquals(List.of(OrderStatus.ACCOUNT_CHANGED),
                results.stream().map(OrderOutputData::getStatus).toList());
        assertEquals(new BigDecimal("1000.00"), portfolios.getCash("Alice"));
        assertEquals(0, portfolios.getPortfolio("Alice").getQuantity("AAPL"));
        assertEquals(3, portfolios.getPortfolio("Alice").getQuantity("MSFT"));
        assertTrue(orders.getOrderHistory("Alice").isEmpty());
    }

    private enum FailedSave {
        HOLDINGS, CASH, ORDER
    }

    private static class LateFailingPortfolio extends SavePortfolioDataAccessObject {
        private FailedSave failAfter;
        private boolean failureTriggered;

        @Override
        public synchronized void savePortfolio(String userName, List<List<Object>> holdings) {
            super.savePortfolio(userName, holdings);
            if (failAfter == FailedSave.HOLDINGS) {
                failureTriggered = true;
                throw new IllegalStateException("Holdings save failed after writing");
            }
        }

        @Override
        public synchronized void saveCash(String userName, BigDecimal cash) {
            super.saveCash(userName, cash);
            if (failAfter == FailedSave.CASH) {
                failureTriggered = true;
                throw new IllegalStateException("Cash save failed after writing");
            }
        }
    }

    private static class LateFailingOrderHistory extends OrderAccountDataAccessObject {
        private boolean failAfterOrderSave;
        private boolean failureTriggered;

        @Override
        public synchronized void saveOrder(Order order) {
            super.saveOrder(order);
            if (failAfterOrderSave) {
                failureTriggered = true;
                throw new IllegalStateException("Order save failed after appending");
            }
        }
    }
}
