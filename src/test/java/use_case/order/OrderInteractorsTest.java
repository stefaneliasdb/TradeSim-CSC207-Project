package use_case.order;

import entity.Order;
import entity.OrderType;
import entity.Portfolio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import use_case.order.buy.BuyOrderInteractor;
import use_case.order.sell.SellOrderInteractor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderInteractorsTest {
    private static final Instant EXECUTED_AT = Instant.parse("2026-11-23T15:30:00Z");
    private static final Clock CLOCK = Clock.fixed(EXECUTED_AT, ZoneOffset.UTC);
    private static final PlaceOrderInputData REQUEST = new PlaceOrderInputData("Alice", "AAPL", 3);

    private final Portfolios portfolios = new Portfolios();
    private final Orders orders = new Orders();
    private final QuoteGateway quotes = new QuoteGateway();
    private final List<OrderOutputData> results = new ArrayList<>();
    private Consumer<OrderOutputData> presenter = results::add;

    @ParameterizedTest
    @EnumSource(Direction.class)
    void successfulTradeSavesPortfolioCashAndOrderBeforePresentation(Direction direction) {
        presenter = result -> {
            assertEquals(1, orders.history.size(), "The order must be saved before FILLED is presented.");
            assertTrue(result.isSuccess());
            results.add(result);
        };

        execute(direction, new PlaceOrderInputData(" Alice ", " aapl ", 3));

        assertEquals("Alice", portfolios.userName);
        assertEquals("AAPL", quotes.symbol);
        assertEquals(1, portfolios.lookups);
        assertEquals(1, quotes.lookups);
        assertEquals(1, portfolios.saves);
        assertEquals(direction == Direction.BUY ? new BigDecimal("69.625") : new BigDecimal("130.375"),
                portfolios.cash);
        assertEquals(direction == Direction.BUY ? 8 : 2, portfolios.quantity("AAPL"));

        final Order order = orders.history.getFirst();
        assertNotNull(UUID.fromString(order.getOrderID()));
        assertEquals("Alice", order.getUserID());
        assertEquals("AAPL", order.getSymbol());
        assertEquals(direction == Direction.BUY ? OrderType.BUY : OrderType.SELL, order.getType());
        assertEquals(3, order.getQuantity());
        assertEquals(new BigDecimal("10.125"), order.getExecutionPrice());
        assertEquals(EXECUTED_AT, order.getExecutedAt());
        assertEquals(new BigDecimal("30.375"), order.getTotalValue());
        assertEquals(1, results.size());
        assertEquals(OrderStatus.FILLED, results.getFirst().getStatus());
        assertEquals(order.getOrderID(), results.getFirst().getOrderID());
        assertEquals(order.getTotalValue(), results.getFirst().getTotalValue());
    }

    @Test
    void buyAcceptsExactBalanceWithoutRoundingFractionalPrices() {
        portfolios.setAccount("0.37037036703703703670", "AAPL", 0);
        quotes.price = Optional.of(new BigDecimal("0.12345678901234567890"));

        execute(Direction.BUY, REQUEST);

        assertTrue(results.getFirst().isSuccess());
        assertEquals(0, portfolios.cash.signum());
        assertEquals(3, portfolios.quantity("AAPL"));
        assertEquals(new BigDecimal("0.37037036703703703670"), results.getFirst().getTotalValue());
    }

    @Test
    void sellAllowsAllOwnedSharesAndPreservesMoneyPrecision() {
        portfolios.setAccount("0.01", "AAPL", 3);
        quotes.price = Optional.of(new BigDecimal("0.12345678901234567890"));

        execute(Direction.SELL, REQUEST);

        assertTrue(results.getFirst().isSuccess());
        assertEquals(new BigDecimal("0.38037036703703703670"), portfolios.cash);
        assertEquals(0, portfolios.quantity("AAPL"));
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void invalidRequestDoesNotReadOrChangeAccount(Direction direction, PlaceOrderInputData request) {
        execute(direction, request);

        assertRejected(OrderStatus.INVALID_REQUEST);
        assertEquals(0, portfolios.lookups);
        assertEquals(0, quotes.lookups);
    }

    static Stream<Arguments> invalidRequests() {
        final List<PlaceOrderInputData> requests = new ArrayList<>();
        requests.add(null);
        requests.add(new PlaceOrderInputData(null, "AAPL", 1));
        requests.add(new PlaceOrderInputData("", "AAPL", 1));
        requests.add(new PlaceOrderInputData(" \t\n", "AAPL", 1));
        requests.add(new PlaceOrderInputData("Alice", null, 1));
        requests.add(new PlaceOrderInputData("Alice", "", 1));
        requests.add(new PlaceOrderInputData("Alice", " \t\n", 1));
        requests.add(new PlaceOrderInputData("Alice", "AAPL", 0));
        requests.add(new PlaceOrderInputData("Alice", "AAPL", -1));
        requests.add(new PlaceOrderInputData("Alice", "AAPL", Integer.MIN_VALUE));
        return Stream.of(Direction.values()).flatMap(direction ->
                requests.stream().map(request -> Arguments.of(direction, request)));
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void symbolNormalizationDoesNotDependOnDefaultLocale(Direction direction) {
        portfolios.setAccount("100.00", "IBM", 5);
        final Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            execute(direction, new PlaceOrderInputData(" Alice ", " ibm\t", 1));
            assertEquals("IBM", quotes.symbol);
            assertEquals("IBM", orders.history.getFirst().getSymbol());
            assertEquals("Alice", portfolios.userName);
        }
        finally {
            Locale.setDefault(previous);
        }
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void missingAccountRejectsWithoutQuoteOrSave(Direction direction) {
        portfolios.holdings = null;

        execute(direction, REQUEST);

        assertRejected(OrderStatus.ACCOUNT_NOT_FOUND);
        assertEquals(0, quotes.lookups);
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void accountLookupFailureIsServiceUnavailable(Direction direction) {
        portfolios.lookupFailure = new IllegalStateException("Storage offline");

        execute(direction, REQUEST);

        assertRejected(OrderStatus.SERVICE_UNAVAILABLE);
        assertEquals(0, quotes.lookups);
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void missingCashIsServiceUnavailable(Direction direction) {
        portfolios.nullCash = true;

        execute(direction, REQUEST);

        assertRejected(OrderStatus.SERVICE_UNAVAILABLE);
        assertEquals(0, quotes.lookups);
    }

    @ParameterizedTest
    @MethodSource("unavailableQuotes")
    void unavailableQuoteRejectsWithoutSaving(Direction direction, Optional<BigDecimal> price) {
        quotes.price = price;

        execute(direction, REQUEST);

        assertRejected(OrderStatus.QUOTE_UNAVAILABLE);
        assertEquals(1, quotes.lookups);
    }

    static Stream<Arguments> unavailableQuotes() {
        final List<Optional<BigDecimal>> prices = new ArrayList<>();
        prices.add(null);
        prices.add(Optional.empty());
        prices.add(Optional.of(BigDecimal.ZERO));
        prices.add(Optional.of(new BigDecimal("-0.01")));
        return Stream.of(Direction.values()).flatMap(direction ->
                prices.stream().map(price -> Arguments.of(direction, price)));
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void quoteGatewayFailureIsQuoteUnavailable(Direction direction) {
        quotes.failure = new IllegalStateException("Quote source offline");

        execute(direction, REQUEST);

        assertRejected(OrderStatus.QUOTE_UNAVAILABLE);
    }

    @Test
    void buyRejectsInsufficientCashWithoutSaving() {
        portfolios.setAccount("30.37499999999999999999", "AAPL", 5);

        execute(Direction.BUY, REQUEST);

        assertRejected(OrderStatus.INSUFFICIENT_CASH);
    }

    @Test
    void buyRejectsHoldingOverflowBeforeLookingUpQuote() {
        portfolios.setAccount("1000", "AAPL", Integer.MAX_VALUE - 2);

        execute(Direction.BUY, REQUEST);

        assertRejected(OrderStatus.HOLDING_LIMIT_EXCEEDED);
        assertEquals(0, quotes.lookups);
    }

    @Test
    void buyAllowsLargestSupportedHolding() {
        portfolios.setAccount("1000", "AAPL", Integer.MAX_VALUE - 3);

        execute(Direction.BUY, REQUEST);

        assertTrue(results.getFirst().isSuccess());
        assertEquals(Integer.MAX_VALUE, portfolios.quantity("AAPL"));
    }

    @Test
    void sellRejectsInsufficientSharesBeforeLookingUpQuote() {
        portfolios.setAccount("100", "AAPL", 2);

        execute(Direction.SELL, REQUEST);

        assertRejected(OrderStatus.INSUFFICIENT_SHARES);
        assertEquals(0, quotes.lookups);
    }

    @Test
    void sellCannotCreateAShortPositionFromAMissingHolding() {
        portfolios.setAccount("100", "AAPL", 0);

        execute(Direction.SELL, new PlaceOrderInputData("Alice", "AAPL", 1));

        assertRejected(OrderStatus.INSUFFICIENT_SHARES);
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void saveFailureIsServiceUnavailable(Direction direction) {
        portfolios.saveFailure = new IllegalStateException("Storage write failed");

        execute(direction, REQUEST);

        assertEquals(1, results.size());
        assertEquals(OrderStatus.SERVICE_UNAVAILABLE, results.getFirst().getStatus());
        assertFalse(results.getFirst().isSuccess());
        assertTrue(orders.history.isEmpty());
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void presenterFailureAfterSavePropagatesWithoutASecondResult(Direction direction) {
        final IllegalStateException failure = new IllegalStateException("View closed");
        presenter = result -> {
            results.add(result);
            throw failure;
        };

        assertSame(failure, assertThrows(IllegalStateException.class, () -> execute(direction, REQUEST)));

        assertEquals(1, portfolios.saves);
        assertEquals(1, orders.history.size());
        assertEquals(1, results.size());
        assertEquals(OrderStatus.FILLED, results.getFirst().getStatus());
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void consecutiveTradesHaveDistinctOrderIDs(Direction direction) {
        execute(direction, new PlaceOrderInputData("Alice", "AAPL", 1));
        execute(direction, new PlaceOrderInputData("Alice", "AAPL", 1));

        assertEquals(2, orders.history.size());
        assertNotEquals(orders.history.get(0).getOrderID(), orders.history.get(1).getOrderID());
        assertTrue(results.stream().allMatch(OrderOutputData::isSuccess));
    }

    private void execute(Direction direction, PlaceOrderInputData request) {
        if (direction == Direction.BUY) {
            new BuyOrderInteractor(quotes, orders, portfolios, presenter::accept, CLOCK).execute(request);
        }
        else {
            new SellOrderInteractor(quotes, orders, portfolios, presenter::accept, CLOCK).execute(request);
        }
    }

    private void assertRejected(OrderStatus status) {
        assertEquals(1, results.size());
        final OrderOutputData result = results.getFirst();
        assertEquals(status, result.getStatus());
        assertFalse(result.isSuccess());
        assertNull(result.getOrderID());
        assertNull(result.getTotalValue());
        assertEquals(0, portfolios.saves);
        assertTrue(orders.history.isEmpty());
    }

    private enum Direction {
        BUY, SELL
    }

    /** The user's portfolio and cash, in memory. Starts with 100.00 cash and 5 AAPL shares. */
    private static final class Portfolios implements OrderPortfolioDataAccessInterface {
        private List<List<Object>> holdings;
        private BigDecimal cash;
        private int lookups;
        private int saves;
        private String userName;
        private RuntimeException lookupFailure;
        private RuntimeException saveFailure;
        private boolean nullCash;

        Portfolios() {
            setAccount("100.00", "AAPL", 5);
        }

        void setAccount(String startingCash, String symbol, int quantity) {
            cash = new BigDecimal(startingCash);
            holdings = new ArrayList<>();
            if (quantity > 0) {
                holdings.add(List.of(symbol, quantity, BigDecimal.valueOf(quantity), EXECUTED_AT.minusSeconds(60)));
            }
        }

        int quantity(String symbol) {
            return getPortfolio(userName).getQuantity(symbol);
        }

        @Override
        public boolean hasPortfolio(String requestedUserName) {
            lookups++;
            userName = requestedUserName;
            if (lookupFailure != null) {
                throw lookupFailure;
            }
            return holdings != null;
        }

        @Override
        public Portfolio getPortfolio(String requestedUserName) {
            final Portfolio portfolio = new Portfolio();
            for (List<Object> holding : holdings) {
                final int quantity = (int) holding.get(1);
                portfolio.addShares((String) holding.get(0), quantity,
                        ((BigDecimal) holding.get(2)).divide(BigDecimal.valueOf(quantity), 10, RoundingMode.HALF_UP),
                        (Instant) holding.get(3));
            }
            return portfolio;
        }

        @Override
        public BigDecimal getCash(String requestedUserName) {
            return nullCash ? null : cash;
        }

        @Override
        public void savePortfolio(String requestedUserName, List<List<Object>> newHoldings) {
            saves++;
            if (saveFailure != null) {
                throw saveFailure;
            }
            holdings = newHoldings;
        }

        @Override
        public void saveCash(String requestedUserName, BigDecimal newCash) {
            cash = newCash;
        }
    }

    private static final class Orders implements OrderAccountDataAccessInterface {
        private final List<Order> history = new ArrayList<>();

        @Override
        public void saveOrder(Order order) {
            history.add(order);
        }

        @Override
        public List<Order> getOrderHistory(String userName) {
            return new ArrayList<>(history);
        }
    }

    private static final class QuoteGateway implements OrderQuoteGateway {
        private Optional<BigDecimal> price = Optional.of(new BigDecimal("10.125"));
        private RuntimeException failure;
        private int lookups;
        private String symbol;

        @Override
        public Optional<BigDecimal> findPrice(String requestedSymbol) {
            lookups++;
            symbol = requestedSymbol;
            if (failure != null) {
                throw failure;
            }
            return price;
        }
    }
}
