package interface_adapter.login;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.Objects;

/** Observable login state. The app listens for a logged-in state to open the user's screens. */
public final class LoginViewModel {
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private volatile LoginState state = LoginState.empty();

    public LoginState getState() {
        return state;
    }

    public void setState(LoginState state) {
        this.state = Objects.requireNonNull(state);
        // Old value null: every result is reported, even if it repeats the last message.
        support.firePropertyChange("state", null, state);
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
