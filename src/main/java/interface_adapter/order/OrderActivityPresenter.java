package interface_adapter.order;

import use_case.order.activity.OrderActivityOutputBoundary;
import use_case.order.activity.OrderActivityOutputData;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Formats the user's cash, holdings and order history for the order activity panel. */
public final class OrderActivityPresenter implements OrderActivityOutputBoundary {
    private final DateTimeFormatter time = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    private final OrderActivityViewModel orderActivityViewModel;

    public OrderActivityPresenter(OrderActivityViewModel orderActivityViewModel) {
        this.orderActivityViewModel = orderActivityViewModel;
    }

    @Override
    public void prepareSuccessView(OrderActivityOutputData outputData) {
        String holdingsText = outputData.getHoldings().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getKey() + ": " + entry.getValue())
                .collect(Collectors.joining("   |   "));
        List<String> trades = outputData.getTrades().stream()
                .sorted(Comparator.comparing(OrderActivityOutputData.Trade::executedAt).reversed())
                .map(trade -> time.format(trade.executedAt()) + "   " + trade.type() + " "
                        + trade.quantity() + " " + trade.symbol() + "   USD "
                        + money(trade.totalValue()))
                .toList();
        orderActivityViewModel.setState(new OrderActivityState("Cash: USD " + money(outputData.getCash()),
                holdingsText.isEmpty() ? "Shares: none" : "Shares: " + holdingsText, trades));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        orderActivityViewModel.notifyRefreshFailed();
    }

    private static String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
