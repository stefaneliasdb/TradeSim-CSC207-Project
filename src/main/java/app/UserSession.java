package app;

import data_access.CachedQuoteDataAccessObject;
import data_access.SaveNetworthDataAccessObject;
import data_access.TradingAccountDataAccessObject;
import data_access.ViewNetworthDataAccessObject;
import data_access.order.OrderAccountAdapter;
import data_access.order.OrderAccountData;
import data_access.order.OrderAccountStore;
import data_access.order.StockOrderQuoteGateway;
import interface_adapter.ViewNetworth.SaveNetworthController;
import interface_adapter.ViewNetworth.SaveNetworthPresenter;
import interface_adapter.ViewNetworth.UserHomeViewModel;
import interface_adapter.ViewNetworth.ViewNetworthController;
import interface_adapter.ViewNetworth.ViewNetworthPresenter;
import interface_adapter.ViewNetworth.ViewNetworthViewModel;
import interface_adapter.order.OrderActivityPresenter;
import interface_adapter.order.OrderViewModel;
import interface_adapter.order.buy.BuyOrderController;
import interface_adapter.order.buy.BuyOrderPresenter;
import interface_adapter.order.sell.SellOrderController;
import interface_adapter.order.sell.SellOrderPresenter;
import interface_adapter.portfolio_summary.PortfolioSummaryController;
import interface_adapter.portfolio_summary.PortfolioSummaryPresenter;
import interface_adapter.portfolio_summary.PortfolioSummaryViewModel;
import use_case.ViewStockListDataAccessInterface;
import use_case.order.buy.BuyOrderInteractor;
import use_case.order.sell.SellOrderInteractor;
import use_case.portfolio_summary.PortfolioSummaryInteractor;
import use_case.view_networth.SaveNetworthInteractor;
import use_case.view_networth.ViewNetworthInteractor;
import view.OrderActivityView;
import view.OrderView;
import view.PortfolioSummaryView;
import view.UserHomeView;
import view.ViewNetworthView;

import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.Clock;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Everything that belongs to one signed-in user: orders, portfolio summary and net worth.
 * A new session is built at each login and closed at logout, so nothing from one user
 * (an order screen, a net worth timer) can act for the next user.
 */
final class UserSession {
    private final String userId;
    private final String username;
    private final OrderAccountStore accountStore;
    private final OrderView orderView;
    private final OrderActivityView activityView;
    private final PortfolioSummaryView portfolioView;
    private final UserHomeView homeView;
    private final ViewNetworthView networthHistoryView;
    private final UserHomeViewModel homeViewModel;
    private final SaveNetworthController saveNetworthController;
    private final OrderActivityPresenter activityPresenter = new OrderActivityPresenter();
    private final AtomicLong latestActivityRefresh = new AtomicLong();
    private volatile boolean closed;

    UserSession(String userId, String username, OrderAccountStore accountStore,
                ViewStockListDataAccessInterface liveQuotes, CachedQuoteDataAccessObject valuationQuotes,
                TradingAccountDataAccessObject tradingAccounts,
                SaveNetworthDataAccessObject saveNetworthDataAccess,
                ViewNetworthDataAccessObject viewNetworthDataAccess) {
        this.userId = Objects.requireNonNull(userId);
        this.username = Objects.requireNonNull(username);
        this.accountStore = Objects.requireNonNull(accountStore);

        // Buy and sell orders: always priced with a fresh quote, saved in the shared account store.
        OrderAccountAdapter orderAccounts = new OrderAccountAdapter(accountStore);
        StockOrderQuoteGateway orderQuotes = new StockOrderQuoteGateway(liveQuotes, "USD");
        OrderViewModel orderViewModel = new OrderViewModel();
        BuyOrderController buyController = new BuyOrderController(new BuyOrderInteractor(
                orderQuotes, orderAccounts, new BuyOrderPresenter(orderViewModel), Clock.systemUTC()));
        SellOrderController sellController = new SellOrderController(new SellOrderInteractor(
                orderQuotes, orderAccounts, new SellOrderPresenter(orderViewModel), Clock.systemUTC()));
        activityView = new OrderActivityView();
        orderView = new OrderView(buyController, sellController, orderViewModel,
                () -> this.userId, filledForUser -> afterTrade());

        // Portfolio summary: built from the same account the orders change.
        PortfolioSummaryViewModel portfolioViewModel = new PortfolioSummaryViewModel();
        PortfolioSummaryController portfolioController = new PortfolioSummaryController(
                new PortfolioSummaryInteractor(tradingAccounts, valuationQuotes::findPrice,
                        new PortfolioSummaryPresenter(portfolioViewModel)));
        portfolioView = new PortfolioSummaryView(portfolioController, portfolioViewModel, userId);

        // Net worth: saved every minute while signed in, and shown as a history chart.
        homeViewModel = new UserHomeViewModel();
        saveNetworthController = new SaveNetworthController(new SaveNetworthInteractor(
                saveNetworthDataAccess, tradingAccounts, valuationQuotes::findPrice,
                new SaveNetworthPresenter(homeViewModel)));
        ViewNetworthViewModel networthViewModel = new ViewNetworthViewModel();
        ViewNetworthController viewNetworthController = new ViewNetworthController(
                new ViewNetworthInteractor(new ViewNetworthPresenter(networthViewModel), viewNetworthDataAccess));
        homeView = new UserHomeView(homeViewModel);
        homeView.setController(viewNetworthController);
        homeView.setPreferredSize(new Dimension(700, 210));
        networthHistoryView = new ViewNetworthView(networthViewModel);
    }

    String getUserId() {
        return userId;
    }

    String getUsername() {
        return username;
    }

    OrderView getOrderView() {
        return orderView;
    }

    /** Order entry with the account's cash, shares and trade history under it. */
    JPanel createOrderPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 12));
        panel.setPreferredSize(new Dimension(450, 650));
        panel.add(orderView, BorderLayout.NORTH);
        panel.add(activityView, BorderLayout.CENTER);
        return panel;
    }

    PortfolioSummaryView getPortfolioView() {
        return portfolioView;
    }

    /** The current net worth with its history chart below. */
    JPanel createNetworthPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(homeView, BorderLayout.NORTH);
        panel.add(networthHistoryView, BorderLayout.CENTER);
        return panel;
    }

    /** Loads the user's data and starts the net worth timer. Call once, after the screens are shown. */
    void start() {
        homeViewModel.setUser(userId, username);
        homeViewModel.fireStateChanged();
        saveNetworthController.execute(userId);
        refreshActivity();
        portfolioView.refresh();
    }

    /** Stops background work for this user. */
    void close() {
        closed = true;
        saveNetworthController.stop();
    }

    private void afterTrade() {
        if (closed) {
            return;
        }
        refreshActivity();
        portfolioView.refresh();
    }

    private void refreshActivity() {
        long request = latestActivityRefresh.incrementAndGet();
        new SwingWorker<OrderAccountData, Void>() {
            @Override
            protected OrderAccountData doInBackground() {
                return accountStore.find(userId).orElseThrow();
            }

            @Override
            protected void done() {
                // Only the newest refresh may update the display.
                if (closed || request != latestActivityRefresh.get()) {
                    return;
                }
                try {
                    OrderAccountData account = get();
                    activityView.display(activityPresenter.present(
                            account.cash(), account.holdings(), account.history()));
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    activityView.showRefreshError();
                }
                catch (Exception exception) {
                    activityView.showRefreshError();
                }
            }
        }.execute();
    }
}
