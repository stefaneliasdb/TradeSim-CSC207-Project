package interface_adapter.ViewNetworth;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public interface ViewNetworthViewModelListener {

    void notifyPropertyChanged(Map<LocalDateTime, BigDecimal> networthHistory);
}
