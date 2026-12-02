package view;

import interface_adapter.ViewNetworth.UserHomeViewModel;
import interface_adapter.ViewNetworth.UserHomeViewModelListener;
import interface_adapter.ViewNetworth.ViewNetworthController;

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
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
    private final JLabel statusLabel = new JLabel(" ");
    private final UserHomeViewModel userHomeViewModel;
    private ViewNetworthController viewNetworthController;

    public UserHomeView(UserHomeViewModel userHomeViewModel) {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(700, 450));
        setBackground(Color.WHITE);

        this.userHomeViewModel = userHomeViewModel;
        userHomeViewModel.addListener(this);

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.setBackground(new Color(13, 71, 161));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        usernameLabel.setForeground(Color.WHITE);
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
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(150, 30, 30));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        networthBox.add(Box.createVerticalStrut(6));
        networthBox.add(statusLabel);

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
                String userId = userHomeViewModel.getUserId();
                if (viewNetworthController != null && userId != null) {
                    viewNetworthController.execute(userId);
                }
            }
        });

        bottomPanel.add(viewNetworthButton);

        add(topPanel, BorderLayout.NORTH);
        add(middlePanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public void setController(ViewNetworthController viewNetworthController) {
        this.viewNetworthController = viewNetworthController;
    }

    @Override
    public void notifyStateChanged() {
        // The net worth timer runs in the background; Swing must be updated on its own thread.
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::notifyStateChanged);
            return;
        }
        usernameLabel.setText("Signed in as " + userHomeViewModel.getUserName());
        BigDecimal networth = userHomeViewModel.getNetworth();
        networthLabel.setText(networth == null ? "Calculating..." : currencyFormat.format(networth));
        statusLabel.setText(userHomeViewModel.getErrorMessage());
    }
}