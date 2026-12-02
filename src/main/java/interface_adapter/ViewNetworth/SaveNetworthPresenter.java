package interface_adapter.ViewNetworth;

import use_case.view_networth.SaveNetworthOutputBoundary;
import use_case.view_networth.SaveNetworthOutputData;

/**
 * Shows the logged-in user and their latest net worth on the user home view.
 */
public class SaveNetworthPresenter implements SaveNetworthOutputBoundary {
    private final UserHomeViewModel userHomeViewModel;

    public SaveNetworthPresenter(UserHomeViewModel userHomeViewModel) {
        this.userHomeViewModel = userHomeViewModel;
    }

    @Override
    public void prepareSuccessView(SaveNetworthOutputData saveNetworthOutputData) {
        userHomeViewModel.setState(saveNetworthOutputData.getUserName(),
                saveNetworthOutputData.getNetworth());
        userHomeViewModel.fireStateChanged();
    }
}
