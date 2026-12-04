package use_case.switch_view;

/**
 * The output boundary for the Switch View Use Case.
 */
public interface SwitchViewOutputBoundary {

    /**
     * Prepares the success view for the Switch View Use Case.
     * @param outputData the output data
     */
    void prepareSuccessView(SwitchViewOutputData outputData);
}
