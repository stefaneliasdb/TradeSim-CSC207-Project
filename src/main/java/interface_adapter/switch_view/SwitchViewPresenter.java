package interface_adapter.switch_view;

import interface_adapter.ViewManagerModel;
import use_case.switch_view.SwitchViewOutputBoundary;
import use_case.switch_view.SwitchViewOutputData;

/**
 * The Presenter for the Switch View Use Case.
 */
public class SwitchViewPresenter implements SwitchViewOutputBoundary {

    private final ViewManagerModel viewManagerModel;

    public SwitchViewPresenter(ViewManagerModel viewManagerModel) {
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareSuccessView(SwitchViewOutputData response) {
        viewManagerModel.setState(response.getViewName());
        viewManagerModel.notifyViewChanged();
    }
}
