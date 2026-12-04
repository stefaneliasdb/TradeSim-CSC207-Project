package interface_adapter.switch_view;

import use_case.switch_view.SwitchViewInputBoundary;
import use_case.switch_view.SwitchViewInputData;

/**
 * The controller for the Switch View Use Case.
 */
public class SwitchViewController {

    private final SwitchViewInputBoundary switchViewUseCaseInteractor;

    public SwitchViewController(SwitchViewInputBoundary switchViewUseCaseInteractor) {
        this.switchViewUseCaseInteractor = switchViewUseCaseInteractor;
    }

    /**
     * Executes the Switch View Use Case.
     * @param viewName the name of the view to switch to
     */
    public void execute(String viewName) {
        switchViewUseCaseInteractor.execute(new SwitchViewInputData(viewName));
    }
}
