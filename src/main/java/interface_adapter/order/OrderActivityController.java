package interface_adapter.order;

import use_case.order.activity.OrderActivityInputBoundary;
import use_case.order.activity.OrderActivityInputData;

/**
 * The controller for the Order Activity Use Case.
 */
public class OrderActivityController {

    private final OrderActivityInputBoundary orderActivityUseCaseInteractor;

    public OrderActivityController(OrderActivityInputBoundary orderActivityUseCaseInteractor) {
        this.orderActivityUseCaseInteractor = orderActivityUseCaseInteractor;
    }

    /**
     * Executes the Order Activity Use Case.
     * @param userName the user whose cash, holdings and orders to show
     */
    public void execute(String userName) {
        orderActivityUseCaseInteractor.execute(new OrderActivityInputData(userName));
    }
}
