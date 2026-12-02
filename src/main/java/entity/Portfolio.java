package entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Portfolio {
    private final Map<String, Holding> holdings = new HashMap<>();
    private final List<Order> orderHistory = new ArrayList<>();

    public Portfolio() {
    }

    public List<Holding> getHoldings() {
        return new ArrayList<>(holdings.values());
    }

    public int getQuantity(String symbol) {
        Holding holding = holdings.get(symbol);
        if (holding == null) {
            return 0;
        }
        return holding.quantity();
    }

    public void addShares(String symbol, int quantity, BigDecimal pricePerShare,
                          Instant boughtAt) {
        validateSymbol(symbol);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        if (pricePerShare == null || pricePerShare.signum() < 0) {
            throw new IllegalArgumentException(
                    "Price per share must not be negative or null.");
        }
        if (boughtAt == null) {
            throw new IllegalArgumentException("Purchase time is required.");
        }

        Holding existing = holdings.get(symbol);
        BigDecimal addedCost = pricePerShare.multiply(
                BigDecimal.valueOf(quantity));
        int existingQuantity = 0;
        BigDecimal totalPurchaseCost = addedCost;
        Instant firstPurchasedAt = boughtAt;
        if (existing != null) {
            existingQuantity = existing.quantity();
            totalPurchaseCost = existing.totalPurchaseCost().add(addedCost);
            firstPurchasedAt = existing.firstPurchasedAt();
        }
        int updatedQuantity = existingQuantity + quantity;

        holdings.put(symbol, new Holding(
                symbol, updatedQuantity, totalPurchaseCost, firstPurchasedAt));
    }

    public void removeShares(String symbol, int quantity) {
        validateSymbol(symbol);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }

        Holding existing = holdings.get(symbol);
        if (existing == null || quantity > existing.quantity()) {
            throw new IllegalArgumentException(
                    "Cannot remove more shares than the portfolio holds.");
        }

        int remainingQuantity = existing.quantity() - quantity;
        if (remainingQuantity == 0) {
            holdings.remove(symbol);
            return;
        }

        BigDecimal totalPurchaseCost = existing.totalPurchaseCost();
        BigDecimal remainingQuantityValue =
                BigDecimal.valueOf(remainingQuantity);
        BigDecimal existingQuantityValue =
                BigDecimal.valueOf(existing.quantity());
        BigDecimal remainingPurchaseCost =
                totalPurchaseCost.multiply(remainingQuantityValue);
        remainingPurchaseCost = remainingPurchaseCost.divide(
                existingQuantityValue, 2, RoundingMode.HALF_UP);
        holdings.put(symbol, new Holding(
                symbol, remainingQuantity, remainingPurchaseCost,
                existing.firstPurchasedAt()));
    }

    public List<Order> getOrderHistory() {
        return new ArrayList<>(orderHistory);
    }

    public void addOrder(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required.");
        }
        orderHistory.add(order);
    }

    public BigDecimal getTotalValue(Map<String, BigDecimal> prices) {
        if (prices == null) {
            throw new IllegalArgumentException("Prices are required.");
        }

        BigDecimal totalValue = BigDecimal.ZERO;
        for (Holding holding : holdings.values()) {
            BigDecimal price = prices.get(holding.symbol());
            if (price == null || price.signum() < 0) {
                throw new IllegalArgumentException(
                        "A non-negative price is required for "
                                + holding.symbol() + ".");
            }
            totalValue = totalValue.add(
                    price.multiply(BigDecimal.valueOf(holding.quantity())));
        }
        return totalValue;
    }

    private static void validateSymbol(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            throw new IllegalArgumentException("Stock symbol is required.");
        }
    }
}
