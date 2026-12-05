package use_case.order.sell;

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

/** Validates and executes a sale of owned whole shares; short selling is unsupported. */
public final class SellOrderInteractor implements SellOrderInputBoundary {
    private final OrderQuoteDataAccessInterface quotes;
    private final OrderPortfolioDataAccessInterface accounts;
    private final SellOrderOutputBoundary output;
    private final Clock clock;

    public SellOrderInteractor(OrderQuoteDataAccessInterface quotes, OrderPortfolioDataAccessInterface accounts,
                               SellOrderOutputBoundary output, Clock clock) {
        this.quotes = Objects.requireNonNull(quotes);
        this.accounts = Objects.requireNonNull(accounts);
        this.output = Objects.requireNonNull(output);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(PlaceOrderInputData input) {
        // A presenter failure cannot turn an already committed sale into a rejection.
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
        if (portfolio.getQuantity(symbol) < input.quantity()) {
            return OrderOutputData.rejected(OrderStatus.INSUFFICIENT_SHARES);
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

        final Order order = new Order(UUID.randomUUID().toString(), userID, symbol, OrderType.SELL,
                input.quantity(), price, clock.instant());
        // the trade itself: remove the shares and receive the money
        portfolio.removeShares(symbol, input.quantity());
        final BigDecimal newCash = cash.add(total);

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
