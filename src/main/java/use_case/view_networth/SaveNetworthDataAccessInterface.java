package use_case.view_networth;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface SaveNetworthDataAccessInterface {
    /**
     * Records the user's net worth at the given time.
     * @param userName the username the net worth belongs to
     * @param timePeriod when the net worth was calculated
     * @param networth the net worth
     */
    void saveNetworth(String userName, LocalDateTime timePeriod, BigDecimal networth);
}
