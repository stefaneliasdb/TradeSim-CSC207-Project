package use_case.view_networth;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public class ViewNetworthOutputData {
    Map<LocalDateTime, BigDecimal> networthHistory;

    public ViewNetworthOutputData(Map<LocalDateTime, BigDecimal> networthHistory) {
        this.networthHistory = networthHistory;
    }

    public Map<LocalDateTime, BigDecimal> getNetworthHistory() {
        return networthHistory;
    }
}
