package data_access;

import entity.Order;
import use_case.order.OrderAccountDataAccessInterface;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//in-memory save only
// Each user's order history.
public class OrderAccountDataAccessObject implements OrderAccountDataAccessInterface {

    private final Map<String, List<Order>> userToOrderHistory = new HashMap<String, List<Order>>();

    @Override
    public synchronized void saveOrder(Order order) {
        userToOrderHistory.computeIfAbsent(order.getUserID(), name -> new ArrayList<Order>()).add(order);
    }

    @Override
    public synchronized List<Order> getOrderHistory(String userName) {
        return new ArrayList<Order>(userToOrderHistory.getOrDefault(userName, new ArrayList<Order>()));
    }

    synchronized void restoreOrderHistory(String userName, List<Order> history) {
        if (history.isEmpty()) {
            userToOrderHistory.remove(userName);
        }
        else {
            userToOrderHistory.put(userName, new ArrayList<>(history));
        }
    }
}
