package interface_adapter.order;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.Objects;

/** Observable display state for the user's cash, holdings and order history. */
public final class OrderActivityViewModel {
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private OrderActivityState state;

    public OrderActivityState getState() {
        return state;
    }

    public void setState(OrderActivityState state) {
        this.state = Objects.requireNonNull(state);
        support.firePropertyChange("state", null, state);
    }

    /** Tells the view that the account could not be shown. */
    public void notifyRefreshFailed() {
        support.firePropertyChange("error", null, Boolean.TRUE);
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(Objects.requireNonNull(listener));
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }
}
