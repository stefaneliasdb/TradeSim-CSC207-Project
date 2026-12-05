package use_case.order.activity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Output Data for the Order Activity Use Case.
 */
public class OrderActivityOutputData {

    private final BigDecimal cash;
    private final Map<String, Integer> holdings;
    private final List<Trade> trades;

    public OrderActivityOutputData(BigDecimal cash, Map<String, Integer> holdings, List<Trade> trades) {
        this.cash = cash;
        this.holdings = Map.copyOf(holdings);
        this.trades = List.copyOf(trades);
    }

    public BigDecimal getCash() {
        return cash;
    }

    /**
     * Returns the number of shares the user owns of each symbol.
     * @return symbol to number of shares
     */
    public Map<String, Integer> getHoldings() {
        return holdings;
    }

    public List<Trade> getTrades() {
        return trades;
    }

    /**
     * One completed order, as plain values.
     * @param executedAt when the order was executed
     * @param type BUY or SELL
     * @param quantity the number of shares
     * @param symbol the stock symbol
     * @param totalValue the value of the order
     */
    public record Trade(Instant executedAt, String type, int quantity, String symbol, BigDecimal totalValue) {
    }
}
