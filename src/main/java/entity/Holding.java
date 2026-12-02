package entity;

import java.math.BigDecimal;
import java.time.Instant;

public record Holding(String symbol, int quantity, BigDecimal totalPurchaseCost,
                      Instant firstPurchasedAt) {
    public Holding {
        if (symbol == null || symbol.isBlank()) {
            throw new IllegalArgumentException("Stock symbol is required.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Holding quantity must be positive.");
        }
        if (totalPurchaseCost == null || totalPurchaseCost.signum() < 0) {
            throw new IllegalArgumentException(
                    "Total purchase cost must not be negative or null.");
        }
        if (firstPurchasedAt == null) {
            throw new IllegalArgumentException("Purchase time is required.");
        }
    }
}
