package use_case.view_networth;

import java.math.BigDecimal;
import java.util.Optional;

public interface NetworthStockPriceDataAccessInterface {
    /**
     * Returns the current price of one share of the given stock.
     * @param symbol the stock symbol, for example "AAPL"
     * @return the current price, or empty if it could not be found
     */
    Optional<BigDecimal> findPrice(String symbol);
}
