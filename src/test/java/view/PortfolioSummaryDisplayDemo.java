package view;

import data_access.PortfolioDataStore;
import entity.User;
import interface_adapter.portfolio_summary.PortfolioSummaryController;
import interface_adapter.portfolio_summary.PortfolioSummaryPresenter;
import interface_adapter.portfolio_summary.PortfolioSummaryViewModel;
import use_case.portfolio_summary.PortfolioSummaryStockDataAccessInterface;
import use_case.portfolio_summary.PortfolioSummaryInteractor;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class PortfolioSummaryDisplayDemo {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> showPortfolioSummary());
    }

    private static void showPortfolioSummary() {
        PortfolioDataStore users = new PortfolioDataStore();
        User user = new User("demo", "password");
        Instant purchasedAt = Instant.parse("2025-01-15T12:00:00Z");
        user.getPortfolio().addShares(
                "AAPL", 5, new BigDecimal("180.00"), purchasedAt);
        user.getPortfolio().addShares(
                "MSFT", 3, new BigDecimal("400.00"), purchasedAt);
        users.saveUser(user);

        PortfolioSummaryViewModel viewModel = new PortfolioSummaryViewModel();
        PortfolioSummaryPresenter presenter = new PortfolioSummaryPresenter(viewModel);
        DemoStockData stocks = new DemoStockData();
        PortfolioSummaryInteractor interactor =
                new PortfolioSummaryInteractor(users, stocks, presenter);
        PortfolioSummaryController controller =
                new PortfolioSummaryController(interactor);
        controller.getSummary(user.getuserId());

        JFrame frame = new JFrame("Portfolio Summary Demo");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(
                new PortfolioSummaryView(controller, viewModel, user.getuserId()));
        frame.setPreferredSize(new Dimension(400, 250));
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static class DemoStockData
            implements PortfolioSummaryStockDataAccessInterface {
        private final Map<String, BigDecimal> prices = new HashMap<>();

        private DemoStockData() {
            prices.put("AAPL", new BigDecimal("190.00"));
            prices.put("MSFT", new BigDecimal("420.00"));
        }

        @Override
        public Optional<BigDecimal> findPrice(String symbol) {
            return Optional.ofNullable(prices.get(symbol));
        }
    }
}
