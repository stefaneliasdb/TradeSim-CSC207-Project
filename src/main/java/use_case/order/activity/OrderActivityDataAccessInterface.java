package use_case.order.activity;

import entity.Order;
import use_case.order.OrderAccountSnapshot;

import java.util.List;

/**
 * DAO interface for the Order Activity Use Case.
 */
public interface OrderActivityDataAccessInterface {

    /**
     * Reads the user's account and order history together, so they match each other.
     * @param userName the user to look up
     * @return the user's account and order history
     */
    OrderActivity readActivity(String userName);

    /**
     * A user's account and their completed orders, oldest first.
     * @param account the user's cash and holdings
     * @param history the user's completed orders
     */
    record OrderActivity(OrderAccountSnapshot account, List<Order> history) {
        public OrderActivity {
            history = List.copyOf(history);
        }
    }
}
