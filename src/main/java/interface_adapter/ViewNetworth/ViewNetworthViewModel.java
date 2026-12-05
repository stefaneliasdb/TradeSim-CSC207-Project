package interface_adapter.ViewNetworth;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ViewNetworthViewModel {
    public static final String VIEW_NAME = "view networth";

    private Map<LocalDateTime, BigDecimal> networthHistory;
    private List<ViewNetworthViewModelListener> Listeners = new ArrayList<>();

    public void setNetworthHistory(Map<LocalDateTime, BigDecimal> networthHistory) {
        this.networthHistory = networthHistory;
    }

    public void firePropertyChanged() {
        for (ViewNetworthViewModelListener listener : Listeners) {
            listener.notifyPropertyChanged(networthHistory);
        }
    }

    public void addListener(ViewNetworthViewModelListener listener) {
        Listeners.add(listener);
    }
}
