package data_access.order;

import entity.Stock;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockOrderQuoteAdapterTest {
    @Test
    void adaptsTeamStockProviderWithoutRoundingPrice() {
        final AtomicReference<String> requested = new AtomicReference<>();
        final BigDecimal price = new BigDecimal("123.45678901234567890");
        final StockOrderQuoteAdapter adapter = new StockOrderQuoteAdapter(symbol -> {
            requested.set(symbol);
            return Optional.of(new Stock("aapl", "Apple", "usd", price));
        }, "USD");

        assertEquals(Optional.of(price), adapter.findPrice("AAPL"));
        assertEquals("AAPL", requested.get());
    }

    @Test
    void absentStockProducesNoQuote() {
        final StockOrderQuoteAdapter adapter = new StockOrderQuoteAdapter(symbol -> Optional.empty(), "USD");

        assertTrue(adapter.findPrice("AAPL").isEmpty());
    }

    @Test
    void foreignCurrencyIsRejectedInsteadOfTreatingItAsDollarCash() {
        final StockOrderQuoteAdapter adapter = new StockOrderQuoteAdapter(symbol ->
                Optional.of(new Stock("AAPL", "Apple", "CAD", BigDecimal.TEN)), "USD");

        assertTrue(adapter.findPrice("AAPL").isEmpty());
    }

    @Test
    void mismatchedSymbolCannotBeUsedToExecuteRequestedOrder() {
        final StockOrderQuoteAdapter adapter = new StockOrderQuoteAdapter(symbol ->
                Optional.of(new Stock("MSFT", "Microsoft", "USD", BigDecimal.TEN)), "USD");

        assertTrue(adapter.findPrice("AAPL").isEmpty());
    }

    @Test
    void zeroMarketPriceIsRejected() {
        final StockOrderQuoteAdapter adapter = new StockOrderQuoteAdapter(symbol ->
                Optional.of(new Stock("AAPL", "Apple", "USD", BigDecimal.ZERO)), "USD");

        assertTrue(adapter.findPrice("AAPL").isEmpty());
    }

    @Test
    void providerFailurePropagatesToUseCaseBoundary() {
        final IllegalStateException failure = new IllegalStateException("Market service offline");
        final StockOrderQuoteAdapter adapter = new StockOrderQuoteAdapter(symbol -> {
            throw failure;
        }, "USD");

        assertSame(failure, assertThrows(IllegalStateException.class, () -> adapter.findPrice("AAPL")));
    }
}
