package use_case.view_networth;

import java.math.BigDecimal;
import java.time.LocalTime;

public interface SaveNetworthDataAccessInterface {
    void saveNetworth(String userId, String userName,
                      LocalTime timePeriod, BigDecimal networth);
}
