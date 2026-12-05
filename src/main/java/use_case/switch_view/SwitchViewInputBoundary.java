package use_case.switch_view;

/**
 * Input Boundary for switching to another view.
 */
public interface SwitchViewInputBoundary {

    /**
     * Executes the switch view use case.
     * @param switchViewInputData the input data
     */
    void execute(SwitchViewInputData switchViewInputData);
}
