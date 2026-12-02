package app;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Starts TradeSim on the login screen: log in or sign up, then go to the user home view.
 */
public class LoginMain {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            final AppBuilder appBuilder = new AppBuilder();
            final JFrame application = appBuilder
                    .addLoginView()
                    .addSignupView()
                    .addUserHomeView()
                    .addViewNetworthView()
                    .addSignupUseCase()
                    .addLoginUseCase()
                    .addSaveNetworthUseCase()
                    .addViewNetworthUseCase()
                    .build();

            application.pack();
            application.setLocationRelativeTo(null);
            application.setVisible(true);
        });
    }
}
