package data_access;

import data_access.SavePortfolioDataAccessObject.PortfolioSnapshot;
import entity.Order;
import entity.Portfolio;
import use_case.order.OrderAccountSnapshot;
import use_case.order.OrderPortfolioDataAccessInterface;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Coordinates the shared in-memory portfolio and order history for a trade. */
public final class OrderTradeDataAccessObject implements OrderPortfolioDataAccessInterface {
    private final SavePortfolioDataAccessObject portfolios;
    private final OrderAccountDataAccessObject orders;

    public OrderTradeDataAccessObject(SavePortfolioDataAccessObject portfolios, OrderAccountDataAccessObject orders) {
        this.portfolios = Objects.requireNonNull(portfolios);
        this.orders = Objects.requireNonNull(orders);
    }

    @Override
    public Optional<OrderAccountSnapshot> findAccount(String userName) {
        return portfolios.findSnapshot(userName)
                .map(snapshot -> new OrderAccountSnapshot(snapshot.cash(), snapshot.holdings()));
    }

    @Override
    public boolean commitTrade(Order order, OrderAccountSnapshot expected,
                               Portfolio updatedPortfolio, BigDecimal updatedCash) {
        final String userName = order.getUserID();
        // All operations that need both stores acquire the portfolio monitor first.
        synchronized (portfolios) {
            synchronized (orders) {
                final Optional<PortfolioSnapshot> current = portfolios.findSnapshot(userName);
                if (current.isEmpty() || !sameAccount(current.get(), expected)) {
                    return false;
                }

                final TradeMemento before = new TradeMemento(current.get(), orders.getOrderHistory(userName));
                try {
                    portfolios.saveHoldings(userName, updatedPortfolio.getHoldings());
                    portfolios.saveCash(userName, updatedCash);
                    orders.saveOrder(order);
                }
                catch (RuntimeException exception) {
                    portfolios.restoreSnapshot(userName, before.portfolio());
                    orders.restoreOrderHistory(userName, before.history());
                    throw exception;
                }
                return true;
            }
        }
    }

    /** Returns one consistent account and history for the Order activity panel. */
    public OrderActivity readActivity(String userName) {
        synchronized (portfolios) {
            synchronized (orders) {
                final OrderAccountSnapshot account = findAccount(userName).orElseThrow();
                return new OrderActivity(account, orders.getOrderHistory(userName));
            }
        }
    }

    private static boolean sameAccount(PortfolioSnapshot current, OrderAccountSnapshot expected) {
        return current.cash().compareTo(expected.cash()) == 0 && current.holdings().equals(expected.holdings());
    }

    public record OrderActivity(OrderAccountSnapshot account, List<Order> history) {
        public OrderActivity {
            history = List.copyOf(history);
        }
    }

    private record TradeMemento(PortfolioSnapshot portfolio, List<Order> history) {
        private TradeMemento {
            history = List.copyOf(history);
        }
    }
}
