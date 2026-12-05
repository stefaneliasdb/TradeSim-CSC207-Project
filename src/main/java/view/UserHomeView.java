package view;

import interface_adapter.ViewNetworth.UserHomeViewModel;
import interface_adapter.ViewNetworth.UserHomeViewModelListener;
import interface_adapter.ViewNetworth.UserHomeViewState;
import interface_adapter.ViewNetworth.ViewNetworthController;
import interface_adapter.ViewStockListViewModel;
import interface_adapter.login.LoginViewModel;
import interface_adapter.switch_view.SwitchViewController;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public class UserHomeView extends JPanel implements UserHomeViewModelListener {
    private final JLabel usernameLabel = new JLabel();
    private final JLabel networthLabel = new JLabel();
    private final JButton viewNetworthButton = new JButton("View Net Worth History");
    private final JButton portfolioButton = new JButton("Portfolio");
    private final JButton stocksButton = new JButton("Stocks");
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
    private final UserHomeViewModel userHomeViewModel;
    private ViewNetworthController viewNetworthController;
    private SwitchViewController switchViewController;

    public UserHomeView(UserHomeViewModel userHomeViewModel, LoginViewModel loginViewModel) {
        this.userHomeViewModel = userHomeViewModel;
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(700, 450));
        setBackground(Color.WHITE);

        userHomeViewModel.addListener(this);

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.setBackground(Color.WHITE);
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        usernameLabel.setForeground(Color.DARK_GRAY);
        usernameLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        topPanel.add(usernameLabel);

        // 2. Middle panel: net worth, centered
        JLabel captionLabel = new JLabel("Current Net Worth");
        captionLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        captionLabel.setForeground(Color.GRAY);
        captionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        networthLabel.setFont(new Font("SansSerif", Font.BOLD, 40));
        networthLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        Box networthBox = Box.createVerticalBox();
        networthBox.add(captionLabel);
        networthBox.add(Box.createVerticalStrut(8));
        networthBox.add(networthLabel);

        JPanel middlePanel = new JPanel(new GridBagLayout()); // GridBagLayout centers its child
        middlePanel.setBackground(Color.WHITE);
        middlePanel.add(networthBox);

        // 3. Bottom panel: button
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bottomPanel.setBackground(Color.WHITE);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 20, 10));
        viewNetworthButton.setFont(new Font("SansSerif", Font.PLAIN, 14));
        viewNetworthButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evt) {
                // the username of the user who logged in is kept in the login view model
                viewNetworthController.execute(loginViewModel.getState().getLoggedInUsername());
            }
        });

        bottomPanel.add(viewNetworthButton);

        // 4. Left panel: switch between this screen and the stock screen
        JPanel leftPanel = new JPanel(new GridLayout(0, 1, 0, 8));
        leftPanel.setBackground(new Color(245, 245, 245));
        leftPanel.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));
        portfolioButton.addActionListener(evt -> switchViewController.execute(UserHomeViewModel.VIEW_NAME));
        stocksButton.addActionListener(evt -> switchViewController.execute(ViewStockListViewModel.VIEW_NAME));
        leftPanel.add(portfolioButton);
        leftPanel.add(stocksButton);
        JPanel leftColumn = new JPanel(new BorderLayout());
        leftColumn.setBackground(leftPanel.getBackground());
        leftColumn.add(leftPanel, BorderLayout.NORTH);

        add(topPanel, BorderLayout.NORTH);
        add(leftColumn, BorderLayout.WEST);
        add(middlePanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public void setController(ViewNetworthController viewNetworthController) {
        this.viewNetworthController = viewNetworthController;
    }

    public void setSwitchViewController(SwitchViewController switchViewController) {
        this.switchViewController = switchViewController;
    }

    @Override
    public void notifyStateChanged() {
        // the net worth is saved on a background timer, so update the labels on the Swing thread
        SwingUtilities.invokeLater(() -> {
            UserHomeViewState state = userHomeViewModel.getState();
            usernameLabel.setText(state.getUserName());
            BigDecimal networth = state.getNetworth();
            networthLabel.setText(networth == null ? "" : currencyFormat.format(networth));
        });
    }
}
