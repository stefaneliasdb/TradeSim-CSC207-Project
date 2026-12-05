package use_case.switch_view;

/**
 * The Switch View Interactor.
 */
public class SwitchViewInteractor implements SwitchViewInputBoundary {
    private final SwitchViewOutputBoundary switchViewPresenter;

    public SwitchViewInteractor(SwitchViewOutputBoundary switchViewOutputBoundary) {
        this.switchViewPresenter = switchViewOutputBoundary;
    }

    @Override
    public void execute(SwitchViewInputData switchViewInputData) {
        switchViewPresenter.prepareSuccessView(new SwitchViewOutputData(switchViewInputData.getViewName()));
    }
}
