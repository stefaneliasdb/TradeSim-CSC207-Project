package use_case.order.buy;

import entity.Order;
import entity.OrderType;
import entity.Portfolio;
import use_case.order.OrderAccountSnapshot;
import use_case.order.OrderOutputData;
import use_case.order.OrderPortfolioDataAccessInterface;
import use_case.order.OrderQuoteDataAccessInterface;
import use_case.order.OrderStatus;
import use_case.order.PlaceOrderInputData;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Validates and executes a purchase of whole shares through the Order boundaries. */
public final class BuyOrderInteractor implements BuyOrderInputBoundary {
    private final OrderQuoteDataAccessInterface quotes;
    private final OrderPortfolioDataAccessInterface accounts;
    private final BuyOrderOutputBoundary output;
    private final Clock clock;

    public BuyOrderInteractor(OrderQuoteDataAccessInterface quotes, OrderPortfolioDataAccessInterface accounts,
                              BuyOrderOutputBoundary output, Clock clock) {
        this.quotes = Objects.requireNonNull(quotes);
        this.accounts = Objects.requireNonNull(accounts);
        this.output = Objects.requireNonNull(output);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(PlaceOrderInputData input) {
        // Presentation runs after execution, outside data access error handling.
        output.present(placeOrder(input));
    }

    private OrderOutputData placeOrder(PlaceOrderInputData input) {
        if (input == null || input.userID() == null || input.userID().isBlank()
                || input.symbol() == null || input.symbol().isBlank() || input.quantity() <= 0) {
            return OrderOutputData.rejected(OrderStatus.INVALID_REQUEST);
        }
        final String userID = input.userID().strip();
        final String symbol = input.symbol().strip().toUpperCase(Locale.ROOT);

        final Optional<OrderAccountSnapshot> account;
        try {
            account = accounts.findAccount(userID);
        }
        catch (RuntimeException exception) {
            return OrderOutputData.rejected(OrderStatus.SERVICE_UNAVAILABLE);
        }
        if (account.isEmpty()) {
            return OrderOutputData.rejected(OrderStatus.ACCOUNT_NOT_FOUND);
        }
        final OrderAccountSnapshot before = account.get();
        final Portfolio portfolio = new Portfolio(before.holdings());
        final BigDecimal cash = before.cash();
        if (input.quantity() > Integer.MAX_VALUE - portfolio.getQuantity(symbol)) {
            return OrderOutputData.rejected(OrderStatus.HOLDING_LIMIT_EXCEEDED);
        }

        final Optional<BigDecimal> quote;
        try {
            quote = quotes.findPrice(symbol);
        }
        catch (RuntimeException exception) {
            return OrderOutputData.rejected(OrderStatus.QUOTE_UNAVAILABLE);
        }
        if (quote == null || quote.isEmpty() || quote.get().signum() <= 0) {
            return OrderOutputData.rejected(OrderStatus.QUOTE_UNAVAILABLE);
        }
        final BigDecimal price = quote.get();
        final BigDecimal total = price.multiply(BigDecimal.valueOf(input.quantity()));
        if (cash.compareTo(total) < 0) {
            return OrderOutputData.rejected(OrderStatus.INSUFFICIENT_CASH);
        }

        final Order order = new Order(UUID.randomUUID().toString(), userID, symbol, OrderType.BUY,
                input.quantity(), price, clock.instant());
        // the trade itself: add the shares and pay for them
        portfolio.addShares(symbol, input.quantity(), price, order.getExecutedAt());
        final BigDecimal newCash = cash.subtract(total);

        try {
            if (!accounts.commitTrade(order, before, portfolio, newCash)) {
                return OrderOutputData.rejected(OrderStatus.ACCOUNT_CHANGED);
            }
        }
        catch (RuntimeException exception) {
            return OrderOutputData.rejected(OrderStatus.SERVICE_UNAVAILABLE);
        }
        return OrderOutputData.filled(order);
    }

}
