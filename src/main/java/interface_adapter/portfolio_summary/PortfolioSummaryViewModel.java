package interface_adapter.portfolio_summary;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

public class PortfolioSummaryViewModel {
    public record HoldingRow(
            String symbol,
            int quantity,
            String purchasedAt,
            String currentValue,
            String percentChange) {
    }

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private String message = "";
    private List<HoldingRow> rows = new ArrayList<>();

    public PortfolioSummaryViewModel() {
    }

    public String getMessage() {
        return message;
    }

    public List<HoldingRow> getRows() {
        return new ArrayList<>(rows);
    }

    public void update(String message, List<HoldingRow> rows) {
        String oldMessage = this.message;
        List<HoldingRow> oldRows = this.rows;
        this.message = message;
        this.rows = new ArrayList<>(rows);
        support.firePropertyChange("message", oldMessage, this.message);
        support.firePropertyChange("rows", oldRows, this.rows);
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
