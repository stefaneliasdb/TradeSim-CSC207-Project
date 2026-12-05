package use_case.view_networth;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public interface ViewNetworthDataAccessInterface {

    Map<LocalDateTime, BigDecimal> getHistory(String userName);
}
