package interface_adapter.ViewNetworth;

import use_case.view_networth.SaveNetworthOutputBoundary;
import use_case.view_networth.SaveNetworthOutputData;

/** Shows the latest saved net worth on the user home view. */
public class SaveNetworthPresenter implements SaveNetworthOutputBoundary {
    private final UserHomeViewModel userHomeViewModel;

    public SaveNetworthPresenter(UserHomeViewModel userHomeViewModel) {
        this.userHomeViewModel = userHomeViewModel;
    }

    @Override
    public void prepareSuccessView(SaveNetworthOutputData outputData) {
        userHomeViewModel.setState(outputData.userName(), outputData.networth());
        userHomeViewModel.fireStateChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        userHomeViewModel.setErrorMessage(errorMessage);
        userHomeViewModel.fireStateChanged();
    }
}
