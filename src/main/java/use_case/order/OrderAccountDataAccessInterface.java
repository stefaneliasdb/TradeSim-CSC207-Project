package use_case.order;

import entity.Order;

import java.util.List;

/** What the Buy and Sell Order use cases need to record a user's orders. */
public interface OrderAccountDataAccessInterface {

    /**
     * Adds a completed order to its user's order history.
     * @param order the completed order
     */
    void saveOrder(Order order);

    /**
     * Returns the user's completed orders, oldest first.
     * @param userName the user to look up
     * @return the user's order history
     */
    List<Order> getOrderHistory(String userName);
}
