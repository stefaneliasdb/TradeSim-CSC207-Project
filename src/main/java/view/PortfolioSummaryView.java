package view;

import interface_adapter.portfolio_summary.PortfolioSummaryController;
import interface_adapter.portfolio_summary.PortfolioSummaryViewModel;
import interface_adapter.portfolio_summary.PortfolioSummaryViewModel.HoldingRow;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.concurrent.ExecutionException;

public class PortfolioSummaryView extends JPanel implements ActionListener, PropertyChangeListener {
    private final PortfolioSummaryController controller;
    private final PortfolioSummaryViewModel viewModel;
    private final String userID;
    private final JButton refreshButton = new JButton("Refresh");
    private final JPanel rowsPanel = new JPanel();
    private final JLabel messageLabel = new JLabel();

    private static final Color PAGE_COLOR = new Color(245, 247, 250);
    private static final Color CARD_BORDER_COLOR = new Color(220, 225, 232);
    private static final Color POSITIVE_COLOR = new Color(20, 125, 75);
    private static final Color NEGATIVE_COLOR = new Color(185, 55, 55);

    public PortfolioSummaryView(PortfolioSummaryController controller,
                                PortfolioSummaryViewModel viewModel,
                                String userID) {
        this.controller = controller;
        this.viewModel = viewModel;
        this.userID = userID;

        setLayout(new BorderLayout());
        setBackground(PAGE_COLOR);
        setPreferredSize(new Dimension(420, 600));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);
        JLabel title = new JLabel("My Portfolio");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        JLabel subtitle = new JLabel("Holdings and market values");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(new Color(95, 105, 118));
        titlePanel.add(title);
        titlePanel.add(subtitle);
        header.add(titlePanel, BorderLayout.CENTER);

        refreshButton.setFocusPainted(false);
        header.add(refreshButton, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        rowsPanel.setBackground(PAGE_COLOR);
        rowsPanel.setLayout(new BoxLayout(rowsPanel, BoxLayout.Y_AXIS));
        JScrollPane scrollPane = new JScrollPane(rowsPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(PAGE_COLOR);
        scrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(scrollPane, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(PAGE_COLOR);
        footer.setBorder(BorderFactory.createEmptyBorder(8, 20, 12, 20));
        messageLabel.setForeground(new Color(85, 95, 108));
        footer.add(messageLabel, BorderLayout.CENTER);
        refreshButton.addActionListener(this);
        add(footer, BorderLayout.SOUTH);

        viewModel.addPropertyChangeListener(this);
        renderSummary();
    }

    @Override
    public void actionPerformed(ActionEvent evt) {
        refresh();
    }

    /** Reloads the summary, for example after a trade. Ignored while a reload is already running. */
    public void refresh() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refresh);
            return;
        }
        if (!refreshButton.isEnabled()) {
            return;
        }
        refreshButton.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.getSummary(userID);
                return null;
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    messageLabel.setText("Portfolio refresh was interrupted.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    messageLabel.setText(
                            "Unable to load the portfolio: "
                                    + cause.getMessage());
                }
            }
        }.execute();
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        SwingUtilities.invokeLater(() -> renderSummary());
    }

    private void renderSummary() {
        rowsPanel.removeAll();
        for (HoldingRow holding : viewModel.getRows()) {
            rowsPanel.add(createHoldingCard(holding));
            rowsPanel.add(javax.swing.Box.createVerticalStrut(10));
        }
        messageLabel.setText(viewModel.getMessage());
        rowsPanel.revalidate();
        rowsPanel.repaint();
    }

    private JPanel createHoldingCard(HoldingRow holding) {
        JPanel card = new JPanel(new BorderLayout(12, 0));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BORDER_COLOR),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel holdingInfo = new JPanel();
        holdingInfo.setLayout(new BoxLayout(holdingInfo, BoxLayout.Y_AXIS));
        holdingInfo.setOpaque(false);

        JLabel symbol = new JLabel(holding.symbol());
        symbol.setFont(new Font("SansSerif", Font.BOLD, 17));
        JLabel shares = new JLabel(
                holding.quantity() + " shares | Purchased "
                        + holding.purchasedAt());
        shares.setFont(new Font("SansSerif", Font.PLAIN, 12));
        shares.setForeground(new Color(95, 105, 118));
        holdingInfo.add(symbol);
        holdingInfo.add(shares);

        JPanel valueInfo = new JPanel();
        valueInfo.setLayout(new BoxLayout(valueInfo, BoxLayout.Y_AXIS));
        valueInfo.setOpaque(false);

        JLabel valueLabel = new JLabel("MARKET VALUE");
        valueLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));
        valueLabel.setForeground(new Color(95, 105, 118));
        valueLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);

        JLabel value = new JLabel(holding.currentValue());
        value.setFont(new Font("SansSerif", Font.BOLD, 16));
        value.setAlignmentX(Component.RIGHT_ALIGNMENT);

        JLabel change = new JLabel(holding.percentChange());
        change.setFont(new Font("SansSerif", Font.BOLD, 12));
        if (holding.percentChange().startsWith("-")) {
            change.setForeground(NEGATIVE_COLOR);
        } else if (!holding.percentChange().equals("N/A")) {
            change.setForeground(POSITIVE_COLOR);
        }
        change.setAlignmentX(Component.RIGHT_ALIGNMENT);

        valueInfo.add(valueLabel);
        valueInfo.add(value);
        valueInfo.add(change);

        card.add(holdingInfo, BorderLayout.CENTER);
        card.add(valueInfo, BorderLayout.EAST);
        return card;
    }
}
