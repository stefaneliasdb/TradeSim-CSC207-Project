package use_case.order.activity;

import entity.Holding;
import entity.Order;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Order Activity Interactor.
 */
public class OrderActivityInteractor implements OrderActivityInputBoundary {
    private final OrderActivityDataAccessInterface orderActivityDataAccessObject;
    private final OrderActivityOutputBoundary orderActivityPresenter;

    public OrderActivityInteractor(OrderActivityDataAccessInterface orderActivityDataAccessInterface,
                                   OrderActivityOutputBoundary orderActivityOutputBoundary) {
        this.orderActivityDataAccessObject = orderActivityDataAccessInterface;
        this.orderActivityPresenter = orderActivityOutputBoundary;
    }

    @Override
    public void execute(OrderActivityInputData orderActivityInputData) {
        final OrderActivityDataAccessInterface.OrderActivity activity;
        try {
            activity = orderActivityDataAccessObject.readActivity(orderActivityInputData.getUserName());
        }
        catch (RuntimeException exception) {
            orderActivityPresenter.prepareFailView("The account could not be read.");
            return;
        }

        final Map<String, Integer> holdings = new HashMap<>();
        for (Holding holding : activity.account().holdings()) {
            holdings.put(holding.symbol(), holding.quantity());
        }
        final List<OrderActivityOutputData.Trade> trades = new ArrayList<>();
        for (Order order : activity.history()) {
            trades.add(new OrderActivityOutputData.Trade(order.getExecutedAt(), order.getType().name(),
                    order.getQuantity(), order.getSymbol(), order.getTotalValue()));
        }
        orderActivityPresenter.prepareSuccessView(
                new OrderActivityOutputData(activity.account().cash(), holdings, trades));
    }
}
