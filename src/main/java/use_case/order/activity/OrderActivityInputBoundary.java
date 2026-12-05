package use_case.order.activity;

/**
 * Input Boundary for showing a user's cash, holdings and order history.
 */
public interface OrderActivityInputBoundary {

    /**
     * Executes the order activity use case.
     * @param orderActivityInputData the input data
     */
    void execute(OrderActivityInputData orderActivityInputData);
}
