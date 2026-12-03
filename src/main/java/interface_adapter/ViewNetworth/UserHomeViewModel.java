package interface_adapter.ViewNetworth;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class UserHomeViewModel {
    public static final String VIEW_NAME = "user home";

    private UserHomeViewState userHomeViewState = new UserHomeViewState();
    private List<UserHomeViewModelListener> Listeners = new ArrayList<>();

    public void setState(String userName, BigDecimal networth) {
        userHomeViewState.setUserName(userName);
        userHomeViewState.setNetworth(networth);
    }

    public UserHomeViewState getState() {
        return userHomeViewState;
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
