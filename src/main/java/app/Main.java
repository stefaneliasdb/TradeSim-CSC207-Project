package app;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Starts TradeSim on the login screen. After logging in, the user home view shows the
 * net worth, and the Stocks button opens the stock list and chart (with buy/sell orders).
 */
public class
Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            final AppBuilder appBuilder = new AppBuilder();
            final JFrame application = appBuilder
                    .addLoginView()
                    .addSignupView()
                    .addUserHomeView()
                    .addViewNetworthView()
                    .addStockView()
                    .addSignupUseCase()
                    .addLoginUseCase()
                    .addSaveNetworthUseCase()
                    .addViewNetworthUseCase()
                    .addPortfolioSummaryUseCase()
                    .addSwitchViewUseCase()
                    .build();

            application.setSize(1420, 760);
            application.setLocationRelativeTo(null);
            application.setVisible(true);
        });
    }
}
