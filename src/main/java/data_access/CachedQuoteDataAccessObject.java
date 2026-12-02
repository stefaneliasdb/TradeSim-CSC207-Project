package data_access;

import entity.Stock;
import use_case.ViewStockListDataAccessInterface;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reuses a stock quote for a short time when valuing holdings.
 *
 * <p>The portfolio summary and the net worth timer both price every holding, and the free
 * Twelve Data plan allows only a few requests per minute. Orders do not use this class;
 * they always ask for a fresh quote.
 */
public final class CachedQuoteDataAccessObject implements ViewStockListDataAccessInterface {
    private record CachedStock(Optional<Stock> stock, Instant expiresAt) {
    }

    private final ViewStockListDataAccessInterface source;
    private final Duration maxAge;
    private final Clock clock;
    private final Map<String, CachedStock> cache = new ConcurrentHashMap<>();

    public CachedQuoteDataAccessObject(ViewStockListDataAccessInterface source, Duration maxAge) {
        this(source, maxAge, Clock.systemUTC());
    }

    CachedQuoteDataAccessObject(ViewStockListDataAccessInterface source, Duration maxAge, Clock clock) {
        this.source = Objects.requireNonNull(source);
        this.maxAge = Objects.requireNonNull(maxAge);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public Optional<Stock> findStock(String symbol) {
        Instant now = clock.instant();
        CachedStock cached = cache.get(symbol);
        if (cached != null && now.isBefore(cached.expiresAt())) {
            return cached.stock();
        }
        // Errors are not cached, so the next request tries the market again.
        Optional<Stock> fresh = Objects.requireNonNull(source.findStock(symbol));
        cache.put(symbol, new CachedStock(fresh, now.plus(maxAge)));
        return fresh;
    }

    /** Current price of one share, or empty if the stock was not found. */
    public Optional<BigDecimal> findPrice(String symbol) {
        return findStock(symbol).map(Stock::getCurrentPrice);
    }
}
