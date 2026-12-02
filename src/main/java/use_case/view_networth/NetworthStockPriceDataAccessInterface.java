package use_case.view_networth;

import java.math.BigDecimal;
import java.util.Optional;

/** Current market price of one share, used to value the user's holdings. */
public interface NetworthStockPriceDataAccessInterface {
    Optional<BigDecimal> findPrice(String symbol);
}
