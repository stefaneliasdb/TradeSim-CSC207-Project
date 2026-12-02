package app;

import app.order.DemoOrderMarketData;
import data_access.CachedQuoteDataAccessObject;
import data_access.FileUserDataAccessObject;
import data_access.Pbkdf2PasswordHasher;
import data_access.SaveNetworthDataAccessObject;
import data_access.TradingAccountDataAccessObject;
import data_access.ViewNetworthDataAccessObject;
import data_access.order.FileOrderAccountStore;
import data_access.order.OrderAccountAdapter;
import data_access.order.StockOrderQuoteGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.login.LoginInputData;
import use_case.login.LoginInteractor;
import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;
import use_case.login.SignupInputData;
import use_case.login.SignupInteractor;
import use_case.login.SignupOutputBoundary;
import use_case.order.OrderOutputData;
import use_case.order.OrderStatus;
import use_case.order.PlaceOrderInputData;
import use_case.order.buy.BuyOrderInteractor;
import use_case.order.sell.SellOrderInteractor;
import use_case.portfolio_summary.PortfolioSummaryInputData;
import use_case.portfolio_summary.PortfolioSummaryInteractor;
import use_case.portfolio_summary.PortfolioSummaryOutputData;
import use_case.view_networth.SaveNetworthInputData;
import use_case.view_networth.SaveNetworthInteractor;
import use_case.view_networth.SaveNetworthOutputBoundary;
import use_case.view_networth.SaveNetworthOutputData;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The same objects Main wires together: sign up, trade, then check that the portfolio
 * summary, net worth and a later login all see the same account.
 */
class TradeSimFlowIntegrationTest {
    @TempDir
    Path directory;

    private final List<LoginOutputData> signedIn = new ArrayList<>();
    private final List<String> loginErrors = new ArrayList<>();
    private final List<OrderOutputData> orders = new ArrayList<>();
    private final List<PortfolioSummaryOutputData> summaries = new ArrayList<>();

    private final class LoginResults implements LoginOutputBoundary, SignupOutputBoundary {
        @Override
        public void prepareSuccessView(LoginOutputData output) {
            signedIn.add(output);
        }

        @Override
        public void prepareFailView(String errorMessage) {
            loginErrors.add(errorMessage);
        }
    }

    @Test
    void signupTradeSummaryNetworthAndLoginShareOneAccount() {
        FileUserDataAccessObject users = new FileUserDataAccessObject(directory.resolve("users.json"));
        FileOrderAccountStore store = new FileOrderAccountStore(directory.resolve("accounts.json"));
        TradingAccountDataAccessObject accounts = new TradingAccountDataAccessObject(store, users::findById);
        Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();
        DemoOrderMarketData market = new DemoOrderMarketData();
        CachedQuoteDataAccessObject valuation = new CachedQuoteDataAccessObject(market, Duration.ofSeconds(60));

        new SignupInteractor(users, accounts, hasher, new LoginResults())
                .execute(new SignupInputData("Alice", "secret1", "secret1"));
        assertEquals(List.of(new LoginOutputData("alice", "Alice")), signedIn);
        String userId = signedIn.get(0).userId();

        OrderAccountAdapter orderAccounts = new OrderAccountAdapter(store);
        StockOrderQuoteGateway quotes = new StockOrderQuoteGateway(market, "USD");
        new BuyOrderInteractor(quotes, orderAccounts, orders::add, Clock.systemUTC())
                .execute(new PlaceOrderInputData(userId, "AAPL", 3));
        new SellOrderInteractor(quotes, orderAccounts, orders::add, Clock.systemUTC())
                .execute(new PlaceOrderInputData(userId, "AAPL", 1));
        assertEquals(List.of(OrderStatus.FILLED, OrderStatus.FILLED),
                orders.stream().map(OrderOutputData::getStatus).toList());

        new PortfolioSummaryInteractor(accounts, valuation::findPrice, summaries::add)
                .execute(new PortfolioSummaryInputData(userId));
        PortfolioSummaryOutputData summary = summaries.get(0);
        assertTrue(summary.isSuccess());
        assertEquals(1, summary.getRows().size());
        assertEquals("AAPL", summary.getRows().get(0).symbol());
        assertEquals(2, summary.getRows().get(0).quantity());
        assertEquals(0, new BigDecimal("380.50").compareTo(summary.getRows().get(0).currentValue()));

        // Buying and selling at the same demo price leaves net worth at the starting cash.
        String networthUrl = "jdbc:sqlite:" + directory.resolve("networth.db");
        // Filled in by the net worth timer thread.
        List<SaveNetworthOutputData> networth = new java.util.concurrent.CopyOnWriteArrayList<>();
        SaveNetworthInteractor saver = new SaveNetworthInteractor(new SaveNetworthDataAccessObject(networthUrl),
                accounts, valuation::findPrice, new SaveNetworthOutputBoundary() {
                    @Override
                    public void prepareSuccessView(SaveNetworthOutputData outputData) {
                        networth.add(outputData);
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        throw new AssertionError(errorMessage);
                    }
                });
        saver.execute(new SaveNetworthInputData(userId));
        long deadline = System.currentTimeMillis() + 5000;
        while (networth.isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.onSpinWait();
        }
        saver.stop();
        assertEquals(0, new BigDecimal("10000").compareTo(networth.get(0).networth()));
        assertEquals(1, new ViewNetworthDataAccessObject(networthUrl).getHistory(userId).size());

        // Logging in later keeps the traded account instead of resetting it.
        new LoginInteractor(users, accounts, hasher, new LoginResults())
                .execute(new LoginInputData("alice", "secret1"));
        assertEquals(2, signedIn.size());
        assertEquals(2, (int) store.find(userId).orElseThrow().holdings().get("AAPL"));
        assertTrue(loginErrors.isEmpty());
    }
}
