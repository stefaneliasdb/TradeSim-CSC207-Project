package use_case.order.activity;

/**
 * The output boundary for the Order Activity Use Case.
 */
public interface OrderActivityOutputBoundary {

    /**
     * Prepares the success view for the Order Activity Use Case.
     * @param outputData the output data
     */
    void prepareSuccessView(OrderActivityOutputData outputData);

    /**
     * Prepares the failure view for the Order Activity Use Case.
     * @param errorMessage the explanation of the failure
     */
    void prepareFailView(String errorMessage);
}
