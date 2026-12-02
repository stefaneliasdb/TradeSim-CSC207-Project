package data_access;

import entity.Stock;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CachedQuoteDataAccessObjectTest {
    /** A clock that tests can move forward. */
    private static final class MovingClock extends Clock {
        private Instant now = Instant.parse("2026-12-01T12:00:00Z");

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void quoteIsReusedUntilItExpires() {
        AtomicInteger calls = new AtomicInteger();
        MovingClock clock = new MovingClock();
        CachedQuoteDataAccessObject quotes = new CachedQuoteDataAccessObject(symbol -> {
            calls.incrementAndGet();
            return Optional.of(new Stock(symbol, "Apple", "USD", new BigDecimal(100 + calls.get())));
        }, Duration.ofSeconds(60), clock);

        assertEquals(new BigDecimal(101), quotes.findPrice("AAPL").orElseThrow());
        clock.now = clock.now.plusSeconds(59);
        assertEquals(new BigDecimal(101), quotes.findPrice("AAPL").orElseThrow());
        clock.now = clock.now.plusSeconds(1);
        assertEquals(new BigDecimal(102), quotes.findPrice("AAPL").orElseThrow());
        assertEquals(2, calls.get());
    }

    @Test
    void failuresAreNotCached() {
        AtomicInteger calls = new AtomicInteger();
        CachedQuoteDataAccessObject quotes = new CachedQuoteDataAccessObject(symbol -> {
            if (calls.incrementAndGet() == 1) {
                throw new IllegalStateException("rate limit");
            }
            return Optional.of(new Stock(symbol, "Apple", "USD", BigDecimal.TEN));
        }, Duration.ofSeconds(60), new MovingClock());

        assertThrows(IllegalStateException.class, () -> quotes.findPrice("AAPL"));
        assertEquals(BigDecimal.TEN, quotes.findPrice("AAPL").orElseThrow());
    }
}
