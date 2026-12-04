package app.order;

import data_access.OrderAccountDataAccessObject;
import data_access.SavePortfolioDataAccessObject;
import data_access.order.StockOrderQuoteGateway;
import entity.Order;
import entity.OrderType;
import entity.Stock;
import org.junit.jupiter.api.Test;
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
        final Stock apple = new Stock("AAPL", "Apple", "USD", new BigDecimal("10.125"));
        final StockOrderQuoteGateway quotes = new StockOrderQuoteGateway(symbol ->
                "AAPL".equals(symbol) ? Optional.of(apple) : Optional.empty(), "USD");
        final List<OrderOutputData> results = new ArrayList<>();

        new BuyOrderInteractor(quotes, orders, portfolios, results::add, Clock.fixed(boughtAt, ZoneOffset.UTC))
                .execute(new PlaceOrderInputData(" Alice ", " aapl ", 3));

        assertEquals(new BigDecimal("969.625"), portfolios.getCash("Alice"));
        assertEquals(3, portfolios.getPortfolio("Alice").getQuantity("AAPL"));
        assertEquals(2, portfolios.getPortfolio("Alice").getQuantity("MSFT"));
        apple.updatePrice(new BigDecimal("12.225"));
        new SellOrderInteractor(quotes, orders, portfolios, results::add, Clock.fixed(soldAt, ZoneOffset.UTC))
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
        final StockOrderQuoteGateway quotes = new StockOrderQuoteGateway(symbol ->
                Optional.of(new Stock(symbol, "Apple", "USD", new BigDecimal("10.125"))), "USD");
        final List<OrderOutputData> results = new ArrayList<>();

        new BuyOrderInteractor(quotes, orders, portfolios, results::add, Clock.fixed(now, ZoneOffset.UTC))
                .execute(new PlaceOrderInputData("Alice", "AAPL", 3));

        assertEquals(1, results.size());
        assertEquals(OrderStatus.INSUFFICIENT_CASH, results.getFirst().getStatus());
        assertFalse(results.getFirst().isSuccess());
        assertEquals(new BigDecimal("1.00"), portfolios.getCash("Alice"));
        assertEquals(0, portfolios.getPortfolio("Alice").getQuantity("AAPL"));
        assertEquals(2, portfolios.getPortfolio("Alice").getQuantity("MSFT"));
        assertTrue(orders.getOrderHistory("Alice").isEmpty());
    }
}
