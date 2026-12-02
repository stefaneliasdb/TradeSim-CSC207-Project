package interface_adapter.ViewNetworth;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class UserHomeViewModel {
    private final UserHomeViewState userHomeViewState = new UserHomeViewState();
    // Updated from the net worth timer thread and read on the Swing thread.
    private final List<UserHomeViewModelListener> Listeners = new CopyOnWriteArrayList<>();

    public synchronized void setState(String userName, BigDecimal networth) {
        userHomeViewState.setUserName(userName);
        userHomeViewState.setNetworth(networth);
        userHomeViewState.setErrorMessage("");
    }

    /** Sets the signed-in user and clears any previous user's values. */
    public synchronized void setUser(String userId, String userName) {
        userHomeViewState.setUserId(userId);
        userHomeViewState.setUserName(userName);
        userHomeViewState.setNetworth(null);
        userHomeViewState.setErrorMessage("");
    }

    public synchronized void setErrorMessage(String errorMessage) {
        userHomeViewState.setErrorMessage(errorMessage);
    }

    public synchronized String getUserId() {
        return userHomeViewState.getUserId();
    }

    public synchronized String getUserName() {
        return userHomeViewState.getUserName();
    }

    public synchronized BigDecimal getNetworth() {
        return userHomeViewState.getNetworth();
    }

    public synchronized String getErrorMessage() {
        return userHomeViewState.getErrorMessage();
    }

    public void fireStateChanged() {
        for (UserHomeViewModelListener listener : Listeners) {
            listener.notifyStateChanged();
        }
    }

    public void addListener(UserHomeViewModelListener listener) {
        Listeners.add(listener);
    }
}
