package app;

import app.order.DemoOrderMarketData;
import data_access.CachedQuoteDataAccessObject;
import data_access.FileUserDataAccessObject;
import data_access.NetworthDataConfig;
import data_access.Pbkdf2PasswordHasher;
import data_access.SaveNetworthDataAccessObject;
import data_access.StockMarketDataAccessObject;
import data_access.TradingAccountDataAccessObject;
import data_access.ViewNetworthDataAccessObject;
import data_access.order.FileOrderAccountStore;
import interface_adapter.ViewStockChartController;
import interface_adapter.ViewStockChartPresenter;
import interface_adapter.ViewStockChartViewModel;
import interface_adapter.ViewStockListController;
import interface_adapter.ViewStockListPresenter;
import interface_adapter.ViewStockListViewModel;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;
import interface_adapter.login.SignupController;
import use_case.ViewStockChartDataAccessInterface;
import use_case.ViewStockChartInteractor;
import use_case.ViewStockChartOutputBoundary;
import use_case.ViewStockListDataAccessInterface;
import use_case.ViewStockListInteractor;
import use_case.ViewStockListOutputBoundary;
import use_case.ViewStockListOutputData;
import use_case.login.LoginInteractor;
import use_case.login.SignupInteractor;
import view.LoginView;
import view.ViewStockChartView;
import view.ViewStockListView;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Starts TradeSim: log in or create an account, then browse stocks, trade,
 * see the portfolio and track net worth, all for the signed-in user.
 *
 * <p>Run with {@code --demo} to use fixed offline prices instead of Twelve Data.
 */
public class Main {
    private static final String LOGIN_CARD = "login";
    private static final String SESSION_CARD = "session";

    private final boolean demo;
    private final ViewStockListDataAccessInterface liveQuotes;
    private final ViewStockChartDataAccessInterface charts;
    private final CachedQuoteDataAccessObject valuationQuotes;
    private final FileOrderAccountStore accountStore;
    private final TradingAccountDataAccessObject tradingAccounts;
    private final SaveNetworthDataAccessObject saveNetworthDataAccess;
    private final ViewNetworthDataAccessObject viewNetworthDataAccess;
    private final LoginViewModel loginViewModel = new LoginViewModel();
    private final LoginView loginView;
    private final ViewStockListViewModel stockListViewModel = new ViewStockListViewModel();
    private final ViewStockListView stockListView;
    private final ViewStockChartView chartView;
    private final AtomicLong latestChartRequest = new AtomicLong();
    private final AtomicReference<UserSession> currentSession = new AtomicReference<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final JFrame frame;
    private JPanel sessionPanel;

    public static void main(String[] args) {
        boolean demo = Arrays.asList(args).contains("--demo");
        SwingUtilities.invokeLater(() -> {
            try {
                new Main(demo).show();
            }
            catch (RuntimeException exception) {
                // Do not echo provider details, which could contain an API key.
                JOptionPane.showMessageDialog(null,
                        "TradeSim could not start.\n" + startupHint(exception, demo),
                        "TradeSim", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }

    private static String startupHint(RuntimeException exception, boolean demo) {
        if (!demo && exception.getMessage() != null && exception.getMessage().contains("TWELVE_DATA_API_KEY")) {
            return "TWELVE_DATA_API_KEY is not configured. Add it to the .env file in the project folder\n"
                    + "(and set the run configuration's working directory to that folder),\n"
                    + "or run Main with the --demo program argument for offline prices.";
        }
        return "Check that the TradeSim data folder in your home directory can be written.";
    }

    private Main(boolean demo) {
        this.demo = demo;
        if (demo) {
            DemoOrderMarketData market = new DemoOrderMarketData();
            liveQuotes = market;
            charts = market;
        }
        else {
            StockMarketDataAccessObject market = new StockMarketDataAccessObject();
            liveQuotes = market;
            charts = market;
        }
        valuationQuotes = new CachedQuoteDataAccessObject(liveQuotes, Duration.ofSeconds(60));

        // All saved data lives in the .tradesim folder in the user's home directory.
        Path dataDir = Path.of(System.getProperty("user.home"), ".tradesim");
        FileUserDataAccessObject users = new FileUserDataAccessObject(dataDir.resolve("users.json"));
        // Demo prices are made up, so demo trades are kept apart from real-price trades.
        accountStore = new FileOrderAccountStore(dataDir.resolve(demo ? "accounts-demo.json" : "accounts.json"));
        tradingAccounts = new TradingAccountDataAccessObject(accountStore, users::findById);
        String networthUrl = demo ? "jdbc:sqlite:" + dataDir.resolve("userInfo-demo.db") : NetworthDataConfig.getUrl();
        saveNetworthDataAccess = new SaveNetworthDataAccessObject(networthUrl);
        viewNetworthDataAccess = new ViewNetworthDataAccessObject(networthUrl);

        // Login and account creation.
        Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();
        LoginPresenter loginPresenter = new LoginPresenter(loginViewModel);
        loginView = new LoginView(
                new LoginController(new LoginInteractor(users, tradingAccounts, hasher, loginPresenter)),
                new SignupController(new SignupInteractor(users, tradingAccounts, hasher, loginPresenter)),
                loginViewModel);
        loginViewModel.addPropertyChangeListener(event -> {
            if (event.getNewValue() instanceof LoginState state && state.isLoggedIn()) {
                SwingUtilities.invokeLater(() -> startSession(state.userId(), state.username()));
            }
        });

        // Stock list and chart are the same for every user, so they are built once.
        ViewStockChartViewModel chartViewModel = new ViewStockChartViewModel();
        chartView = new ViewStockChartView(chartViewModel);
        ViewStockChartPresenter visibleChartPresenter = new ViewStockChartPresenter(chartViewModel);
        stockListView = createStockListView();
        stockListViewModel.addPropertyChangeListener(event -> {
            if ("selectedSymbol".equals(event.getPropertyName()) && event.getNewValue() instanceof String symbol) {
                UserSession session = currentSession.get();
                if (session != null) {
                    session.getOrderView().setSymbol(symbol);
                }
                loadChart(symbol, visibleChartPresenter);
            }
        });

        frame = new JFrame(demo ? "TradeSim (demo prices)" : "TradeSim");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        root.add(loginView, LOGIN_CARD);
        frame.setContentPane(root);
        frame.setMinimumSize(new Dimension(1150, 650));
        frame.setSize(1420, 860);
        frame.setLocationRelativeTo(null);
    }

    private void show() {
        cards.show(root, LOGIN_CARD);
        frame.setVisible(true);
    }

    private ViewStockListView createStockListView() {
        ViewStockListPresenter listPresenter = new ViewStockListPresenter(stockListViewModel);
        // The list loads in the background; pass its results to the Swing thread.
        ViewStockListOutputBoundary listOutput = new ViewStockListOutputBoundary() {
            @Override
            public void prepareSuccessView(ViewStockListOutputData output) {
                SwingUtilities.invokeLater(() -> listPresenter.prepareSuccessView(output));
            }

            @Override
            public void prepareFailView(String message) {
                SwingUtilities.invokeLater(() -> listPresenter.prepareFailView(message));
            }
        };
        return new ViewStockListView(
                new ViewStockListController(new ViewStockListInteractor(liveQuotes, listOutput)),
                stockListViewModel);
    }

    /** Loads a chart in the background. Only the most recent selection may update the chart. */
    private void loadChart(String symbol, ViewStockChartPresenter presenter) {
        long request = latestChartRequest.incrementAndGet();
        ViewStockChartOutputBoundary output = new ViewStockChartOutputBoundary() {
            @Override
            public void prepareSuccessView(String resultSymbol, List<entity.HistoricalPrice> prices) {
                SwingUtilities.invokeLater(() -> {
                    if (request == latestChartRequest.get()) {
                        presenter.prepareSuccessView(resultSymbol, prices);
                    }
                });
            }

            @Override
            public void prepareFailView(String errorMessage) {
                SwingUtilities.invokeLater(() -> {
                    if (request == latestChartRequest.get()) {
                        presenter.prepareFailView(errorMessage);
                    }
                });
            }
        };
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                new ViewStockChartController(new ViewStockChartInteractor(charts, output)).execute(symbol);
                return null;
            }
        }.execute();
    }

    private void startSession(String userId, String username) {
        if (currentSession.get() != null) {
            return;
        }
        UserSession session = new UserSession(userId, username, accountStore, liveQuotes, valuationQuotes,
                tradingAccounts, saveNetworthDataAccess, viewNetworthDataAccess);
        currentSession.set(session);

        JPanel trade = new JPanel(new BorderLayout(8, 8));
        trade.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        trade.add(stockListView, BorderLayout.WEST);
        trade.add(chartView, BorderLayout.CENTER);
        trade.add(session.createOrderPanel(), BorderLayout.EAST);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Trade", trade);
        tabs.addTab("Portfolio", session.getPortfolioView());
        tabs.addTab("Net Worth", session.createNetworthPanel());
        // Show current values whenever the portfolio tab is opened.
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedComponent() == session.getPortfolioView()) {
                session.getPortfolioView().refresh();
            }
        });

        sessionPanel = new JPanel(new BorderLayout());
        sessionPanel.add(createTopBar(session), BorderLayout.NORTH);
        sessionPanel.add(tabs, BorderLayout.CENTER);
        root.add(sessionPanel, SESSION_CARD);
        cards.show(root, SESSION_CARD);
        root.revalidate();
        root.repaint();

        String selected = stockListViewModel.getSelectedSymbol();
        if (selected != null) {
            session.getOrderView().setSymbol(selected);
        }
        else {
            // Selecting a stock also loads its chart and fills in the order symbol.
            stockListViewModel.setSelectedSymbol("AAPL");
        }
        session.start();
    }

    private JPanel createTopBar(UserSession session) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(13, 71, 161));
        bar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        JLabel title = new JLabel((demo ? "TradeSim · demo prices" : "TradeSim")
                + "   |   Signed in as " + session.getUsername());
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 15));
        bar.add(title, BorderLayout.CENTER);
        JButton logout = new JButton("Log out");
        logout.setName("logoutButton");
        logout.addActionListener(event -> logout());
        bar.add(logout, BorderLayout.EAST);
        return bar;
    }

    private void logout() {
        UserSession session = currentSession.getAndSet(null);
        if (session != null) {
            session.close();
        }
        if (sessionPanel != null) {
            root.remove(sessionPanel);
            sessionPanel = null;
        }
        loginView.reset();
        cards.show(root, LOGIN_CARD);
        root.revalidate();
        root.repaint();
    }
}
