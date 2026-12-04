package app;

import data_access.SaveNetworthDataAccessObject;
import data_access.OrderAccountDataAccessObject;
import data_access.SavePortfolioDataAccessObject;
import data_access.LoginUserDataAccessObject;
import data_access.StockMarketDataAccessObject;
import data_access.ViewNetworthDataAccessObject;
import data_access.order.StockOrderQuoteGateway;
import entity.HistoricalPrice;
import entity.Holding;
import entity.User;
import entity.UserFactory;
import interface_adapter.portfolio_summary.PortfolioSummaryController;
import interface_adapter.portfolio_summary.PortfolioSummaryPresenter;
import interface_adapter.portfolio_summary.PortfolioSummaryViewModel;
import use_case.portfolio_summary.PortfolioSummaryInteractor;
import use_case.portfolio_summary.PortfolioSummaryUserDataAccessInterface;
import view.PortfolioSummaryView;
import interface_adapter.ViewStockChartController;
import interface_adapter.ViewStockChartPresenter;
import interface_adapter.ViewStockChartViewModel;
import interface_adapter.ViewStockListController;
import interface_adapter.ViewStockListPresenter;
import interface_adapter.ViewStockListViewModel;
import interface_adapter.order.OrderActivityPresenter;
import interface_adapter.order.OrderActivityState;
import interface_adapter.order.OrderViewModel;
import interface_adapter.order.buy.BuyOrderController;
import interface_adapter.order.buy.BuyOrderPresenter;
import interface_adapter.order.sell.SellOrderController;
import interface_adapter.order.sell.SellOrderPresenter;
import use_case.ViewStockChartInteractor;
import use_case.ViewStockChartOutputBoundary;
import use_case.ViewStockListInteractor;
import use_case.order.buy.BuyOrderInteractor;
import use_case.order.sell.SellOrderInteractor;
import view.OrderActivityView;
import view.OrderView;
import view.ViewStockChartView;
import view.ViewStockListView;
import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNetworth.SaveNetworthController;
import interface_adapter.ViewNetworth.SaveNetworthPresenter;
import interface_adapter.ViewNetworth.UserHomeViewModel;
import interface_adapter.ViewNetworth.ViewNetworthController;
import interface_adapter.ViewNetworth.ViewNetworthPresenter;
import interface_adapter.ViewNetworth.ViewNetworthViewModel;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupPresenter;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.switch_view.SwitchViewController;
import interface_adapter.switch_view.SwitchViewPresenter;
import use_case.login.LoginInputBoundary;
import use_case.login.LoginInteractor;
import use_case.login.LoginOutputBoundary;
import use_case.signup.SignupInputBoundary;
import use_case.signup.SignupInteractor;
import use_case.signup.SignupOutputBoundary;
import use_case.switch_view.SwitchViewInputBoundary;
import use_case.switch_view.SwitchViewInteractor;
import use_case.switch_view.SwitchViewOutputBoundary;
import use_case.view_networth.SaveNetworthInputBoundary;
import use_case.view_networth.SaveNetworthInteractor;
import use_case.view_networth.ViewNetworthInputBoundary;
import use_case.view_networth.ViewNetworthInteractor;
import use_case.view_networth.ViewNetworthOutputBoundary;
import view.LoginView;
import view.SignupView;
import view.UserHomeView;
import view.ViewManager;
import view.ViewNetworthView;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Builds the application: creates the views and connects each use case to them.
 * The views must be added before the use cases that use them.
 */
public class AppBuilder {
    // The user accounts are kept in their own database, separate from the net worth data.
    private static final String USER_DATABASE_URL = "jdbc:sqlite:accounts.db";

    private final JPanel cardPanel = new JPanel();
    private final CardLayout cardLayout = new CardLayout();
    private final UserFactory userFactory = new UserFactory();
    private final ViewManagerModel viewManagerModel = new ViewManagerModel();
    private final ViewManager viewManager = new ViewManager(cardPanel, cardLayout, viewManagerModel);

    // DAO version using a local SQLite database
    private final LoginUserDataAccessObject userDataAccessObject =
            new LoginUserDataAccessObject(USER_DATABASE_URL, userFactory);
    // The user's portfolio and cash. Shared by net worth and buy/sell orders, so trades update the
    // same portfolio that the net worth is calculated from.
    private final SavePortfolioDataAccessObject savePortfolioDataAccessObject =
            new SavePortfolioDataAccessObject();
    // Each user's buy/sell order history.
    private final OrderAccountDataAccessObject orderAccountDataAccessObject =
            new OrderAccountDataAccessObject();
    private final StockMarketDataAccessObject stockMarketDataAccessObject =
            new StockMarketDataAccessObject();

    private LoginViewModel loginViewModel;
    private LoginView loginView;
    private SignupViewModel signupViewModel;
    private SignupView signupView;
    private UserHomeViewModel userHomeViewModel;
    private UserHomeView userHomeView;
    // the Portfolio screen: the net worth, with the portfolio summary on the right
    private final JPanel portfolioScreen = new JPanel(new BorderLayout());
    private ViewNetworthViewModel viewNetworthViewModel;
    private ViewNetworthView viewNetworthView;
    private SwitchViewController switchViewController;

    public AppBuilder() {
        cardPanel.setLayout(cardLayout);
    }

    public AppBuilder addLoginView() {
        loginViewModel = new LoginViewModel();
        loginView = new LoginView(loginViewModel);
        cardPanel.add(loginView, LoginViewModel.VIEW_NAME);
        return this;
    }

    public AppBuilder addSignupView() {
        signupViewModel = new SignupViewModel();
        signupView = new SignupView(signupViewModel);
        cardPanel.add(signupView, SignupViewModel.VIEW_NAME);
        return this;
    }

    public AppBuilder addUserHomeView() {
        userHomeViewModel = new UserHomeViewModel();
        userHomeView = new UserHomeView(userHomeViewModel, loginViewModel);
        portfolioScreen.add(userHomeView, BorderLayout.CENTER);
        cardPanel.add(portfolioScreen, UserHomeViewModel.VIEW_NAME);
        return this;
    }

    public AppBuilder addViewNetworthView() {
        viewNetworthViewModel = new ViewNetworthViewModel();
        viewNetworthView = new ViewNetworthView(viewNetworthViewModel);
        cardPanel.add(viewNetworthView, ViewNetworthViewModel.VIEW_NAME);
        return this;
    }

    /**
     * Adds the stock screen: the stock list and chart (View Stock List / View Stock Chart Use Cases)
     * and buy/sell (Buy Order / Sell Order Use Cases) for the logged-in user.
     * Orders change the user's portfolio and cash in the SavePortfolioDataAccessObject.
     * @return this builder
     */
    public AppBuilder addStockView() {
        // Stock chart
        final ViewStockChartViewModel chartViewModel = new ViewStockChartViewModel();
        final ViewStockChartPresenter chartPresenter = new ViewStockChartPresenter(chartViewModel);
        final ViewStockChartView chartView = new ViewStockChartView(chartViewModel);

        // Stock list
        final ViewStockListViewModel stockListViewModel = new ViewStockListViewModel();
        final ViewStockListPresenter stockListPresenter = new ViewStockListPresenter(stockListViewModel);
        final ViewStockListView stockListView = new ViewStockListView(new ViewStockListController(
                new ViewStockListInteractor(stockMarketDataAccessObject, stockListPresenter)),
                stockListViewModel);

        // Buy and sell orders act on the logged-in user's portfolio and cash
        final StockOrderQuoteGateway quotes = new StockOrderQuoteGateway(stockMarketDataAccessObject, "USD");
        final OrderViewModel orderViewModel = new OrderViewModel();
        final BuyOrderController buyOrderController = new BuyOrderController(new BuyOrderInteractor(
                quotes, orderAccountDataAccessObject, savePortfolioDataAccessObject,
                new BuyOrderPresenter(orderViewModel), Clock.systemUTC()));
        final SellOrderController sellOrderController = new SellOrderController(new SellOrderInteractor(
                quotes, orderAccountDataAccessObject, savePortfolioDataAccessObject,
                new SellOrderPresenter(orderViewModel), Clock.systemUTC()));

        // The user's cash, holdings and orders, shown under the buy/sell form
        final OrderActivityView orderActivityView = new OrderActivityView();
        final OrderActivityPresenter orderActivityPresenter = new OrderActivityPresenter();
        final Consumer<String> refreshAccount = userName -> new SwingWorker<OrderActivityState, Void>() {
            @Override
            protected OrderActivityState doInBackground() {
                final Map<String, Integer> holdings = new HashMap<>();
                for (Holding holding : savePortfolioDataAccessObject.getPortfolio(userName).getHoldings()) {
                    holdings.put(holding.symbol(), holding.quantity());
                }
                return orderActivityPresenter.present(savePortfolioDataAccessObject.getCash(userName),
                        holdings, orderAccountDataAccessObject.getOrderHistory(userName));
            }

            @Override
            protected void done() {
                try {
                    orderActivityView.display(get());
                }
                catch (InterruptedException | ExecutionException exception) {
                    orderActivityView.showRefreshError();
                }
            }
        }.execute();

        final OrderView orderView = new OrderView(buyOrderController, sellOrderController, orderViewModel,
                () -> loginViewModel.getState().getLoggedInUsername(), refreshAccount);
        orderView.setSymbol("AAPL");

        // Picking a stock in the list shows its chart and fills in the order form
        final AtomicLong latestChartRequest = new AtomicLong();
        stockListViewModel.addPropertyChangeListener(event -> {
            if ("selectedSymbol".equals(event.getPropertyName())
                    && event.getNewValue() instanceof String symbol) {
                orderView.setSymbol(symbol);
                loadChart(chartPresenter, symbol, latestChartRequest);
            }
        });

        // Lay out the stock and order views:
        // stock list | chart | buy/sell form above the user's cash, holdings and orders.
        // On the left are the same Portfolio / Stocks buttons as the home screen.
        final JButton portfolioButton = new JButton("Portfolio");
        final JButton stocksButton = new JButton("Stocks");
        portfolioButton.addActionListener(evt -> switchViewController.execute(UserHomeViewModel.VIEW_NAME));
        stocksButton.addActionListener(evt -> switchViewController.execute(ViewStockListViewModel.VIEW_NAME));
        final JPanel buttonPanel = new JPanel(new GridLayout(0, 1, 0, 8));
        buttonPanel.setBackground(new Color(245, 245, 245));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));
        buttonPanel.add(portfolioButton);
        buttonPanel.add(stocksButton);
        final JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(buttonPanel.getBackground());
        leftPanel.add(buttonPanel, BorderLayout.NORTH);

        final JPanel orderPanel = new JPanel(new BorderLayout(8, 12));
        orderPanel.setPreferredSize(new Dimension(420, 600));
        orderPanel.add(orderView, BorderLayout.NORTH);
        orderPanel.add(orderActivityView, BorderLayout.CENTER);

        final JPanel marketPanel = new JPanel(new BorderLayout(8, 8));
        marketPanel.add(stockListView, BorderLayout.WEST);
        marketPanel.add(chartView, BorderLayout.CENTER);

        final JPanel stockScreen = new JPanel(new BorderLayout(8, 8));
        stockScreen.add(leftPanel, BorderLayout.WEST);
        stockScreen.add(marketPanel, BorderLayout.CENTER);
        stockScreen.add(orderPanel, BorderLayout.EAST);
        cardPanel.add(stockScreen, ViewStockListViewModel.VIEW_NAME);

        // Show the logged-in user's latest cash and holdings each time the stock screen opens
        viewManagerModel.addListener(() -> {
            if (ViewStockListViewModel.VIEW_NAME.equals(viewManagerModel.getCurrentViewName())) {
                refreshAccount.accept(loginViewModel.getState().getLoggedInUsername());
            }
        });
        return this;
    }

    private void loadChart(ViewStockChartPresenter chartPresenter, String symbol, AtomicLong latestRequest) {
        // only the most recent chart request may update the chart
        final long request = latestRequest.incrementAndGet();
        final ViewStockChartOutputBoundary chartOutputBoundary = new ViewStockChartOutputBoundary() {
            @Override
            public void prepareSuccessView(String resultSymbol, List<HistoricalPrice> prices) {
                SwingUtilities.invokeLater(() -> {
                    if (request == latestRequest.get()) {
                        chartPresenter.prepareSuccessView(resultSymbol, prices);
                    }
                });
            }

            @Override
            public void prepareFailView(String errorMessage) {
                SwingUtilities.invokeLater(() -> {
                    if (request == latestRequest.get()) {
                        chartPresenter.prepareFailView("Chart unavailable for " + symbol);
                    }
                });
            }
        };
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                new ViewStockChartController(new ViewStockChartInteractor(
                        stockMarketDataAccessObject, chartOutputBoundary)).execute(symbol);
                return null;
            }
        }.execute();
    }

    public AppBuilder addSignupUseCase() {
        final SignupOutputBoundary signupOutputBoundary = new SignupPresenter(viewManagerModel,
                signupViewModel, loginViewModel);
        final SignupInputBoundary userSignupInteractor = new SignupInteractor(
                userDataAccessObject, signupOutputBoundary, userFactory);

        final SignupController controller = new SignupController(userSignupInteractor);
        signupView.setSignupController(controller);
        return this;
    }

    public AppBuilder addLoginUseCase() {
        final LoginOutputBoundary loginOutputBoundary = new LoginPresenter(viewManagerModel,
                loginViewModel);
        final LoginInputBoundary loginInteractor = new LoginInteractor(
                userDataAccessObject, loginOutputBoundary);

        final LoginController loginController = new LoginController(loginInteractor);
        loginView.setLoginController(loginController);
        return this;
    }

    /**
     * Adds the Save Net Worth Use Case, which the login view starts when a login completes.
     * @return this builder
     */
    public AppBuilder addSaveNetworthUseCase() {
        final SaveNetworthInputBoundary saveNetworthInteractor = new SaveNetworthInteractor(
                new SaveNetworthDataAccessObject(), savePortfolioDataAccessObject,
                userDataAccessObject, stockMarketDataAccessObject,
                new SaveNetworthPresenter(userHomeViewModel));

        final SaveNetworthController saveNetworthController =
                new SaveNetworthController(saveNetworthInteractor);
        loginView.setSaveNetworthController(saveNetworthController);
        return this;
    }

    /**
     * Adds the View Net Worth Use Case, which the button on the user home view starts.
     * @return this builder
     */
    public AppBuilder addViewNetworthUseCase() {
        final ViewNetworthOutputBoundary viewNetworthOutputBoundary =
                new ViewNetworthPresenter(viewNetworthViewModel, viewManagerModel);
        final ViewNetworthInputBoundary viewNetworthInteractor = new ViewNetworthInteractor(
                viewNetworthOutputBoundary, new ViewNetworthDataAccessObject());

        final ViewNetworthController viewNetworthController = new ViewNetworthController(viewNetworthInteractor);
        userHomeView.setController(viewNetworthController);
        return this;
    }

    /**
     * Adds the Switch View Use Case, which the Register, Back to login, Back, Portfolio and Stocks
     * buttons use to open another view.
     * @return this builder
     */
    public AppBuilder addSwitchViewUseCase() {
        final SwitchViewOutputBoundary switchViewOutputBoundary = new SwitchViewPresenter(viewManagerModel);
        final SwitchViewInputBoundary switchViewInteractor = new SwitchViewInteractor(switchViewOutputBoundary);

        switchViewController = new SwitchViewController(switchViewInteractor);
        loginView.setSwitchViewController(switchViewController);
        signupView.setSwitchViewController(switchViewController);
        userHomeView.setSwitchViewController(switchViewController);
        viewNetworthView.setSwitchViewController(switchViewController);
        return this;
    }

    /**
     * Adds the Portfolio Summary Use Case: the logged-in user's holdings and their market values,
     * shown on the Portfolio screen next to the net worth.
     * @return this builder
     */
    public AppBuilder addPortfolioSummaryUseCase() {
        // the logged-in user, with the portfolio that their trades have built up
        final PortfolioSummaryUserDataAccessInterface portfolioSummaryUsers = userName -> {
            final User user = userDataAccessObject.get(userName);
            if (user == null || !savePortfolioDataAccessObject.hasPortfolio(userName)) {
                return null;
            }
            user.setPortfolio(savePortfolioDataAccessObject.getPortfolio(userName));
            return user;
        };
        final PortfolioSummaryViewModel portfolioSummaryViewModel = new PortfolioSummaryViewModel();
        final PortfolioSummaryController portfolioSummaryController = new PortfolioSummaryController(
                new PortfolioSummaryInteractor(portfolioSummaryUsers, stockMarketDataAccessObject,
                        new PortfolioSummaryPresenter(portfolioSummaryViewModel)));

        portfolioScreen.add(new PortfolioSummaryView(portfolioSummaryViewModel), BorderLayout.EAST);

        // The summary is loaded each time the Portfolio screen is opened (including right after login),
        // so it shows the latest trades
        viewManagerModel.addListener(() -> {
            final String userName = loginViewModel.getState().getLoggedInUsername();
            if (UserHomeViewModel.VIEW_NAME.equals(viewManagerModel.getCurrentViewName()) && userName != null) {
                loadPortfolioSummary(portfolioSummaryController, userName);
            }
        });
        return this;
    }

    private void loadPortfolioSummary(PortfolioSummaryController controller, String userName) {
        // the summary asks for live prices, so load it off the Swing thread
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.getSummary(userName);
                return null;
            }
        }.execute();
    }

    public JFrame build() {
        final JFrame application = new JFrame("TradeSim");
        application.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        application.add(cardPanel);

        // the application starts on the login screen
        viewManagerModel.setState(LoginViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();

        return application;
    }
}
