package use_case.order.buy;

import entity.Holding;
import entity.Order;
import entity.OrderType;
import entity.Portfolio;
import use_case.order.OrderAccountDataAccessInterface;
import use_case.order.OrderOutputData;
import use_case.order.OrderQuoteGateway;
import use_case.order.OrderStatus;
import use_case.order.OrderPortfolioDataAccessInterface;
import use_case.order.PlaceOrderInputData;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Validates and executes a purchase of whole shares through the Order boundaries. */
public final class BuyOrderInteractor implements BuyOrderInputBoundary {
    private final OrderQuoteGateway quotes;
    private final OrderAccountDataAccessInterface orders;
    private final OrderPortfolioDataAccessInterface portfolios;
    private final BuyOrderOutputBoundary output;
    private final Clock clock;

    public BuyOrderInteractor(OrderQuoteGateway quotes, OrderAccountDataAccessInterface orders,
                              OrderPortfolioDataAccessInterface portfolios,
                              BuyOrderOutputBoundary output, Clock clock) {
        this.quotes = Objects.requireNonNull(quotes);
        this.orders = Objects.requireNonNull(orders);
        this.portfolios = Objects.requireNonNull(portfolios);
        this.output = Objects.requireNonNull(output);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(PlaceOrderInputData input) {
        // Presentation runs after execution, outside gateway failure handling.
        output.present(placeOrder(input));
    }

    private OrderOutputData placeOrder(PlaceOrderInputData input) {
        if (input == null || input.userID() == null || input.userID().isBlank()
                || input.symbol() == null || input.symbol().isBlank() || input.quantity() <= 0) {
            return OrderOutputData.rejected(OrderStatus.INVALID_REQUEST);
        }
        final String userID = input.userID().strip();
        final String symbol = input.symbol().strip().toUpperCase(Locale.ROOT);

        final Portfolio portfolio;
        final BigDecimal cash;
        try {
            portfolio = portfolios.hasPortfolio(userID) ? portfolios.getPortfolio(userID) : null;
            cash = portfolio == null ? null : portfolios.getCash(userID);
        }
        catch (RuntimeException exception) {
            return OrderOutputData.rejected(OrderStatus.SERVICE_UNAVAILABLE);
        }
        if (portfolio == null) {
            return OrderOutputData.rejected(OrderStatus.ACCOUNT_NOT_FOUND);
        }
        if (cash == null) {
            return OrderOutputData.rejected(OrderStatus.SERVICE_UNAVAILABLE);
        }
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
            portfolios.savePortfolio(userID, toHoldingsList(portfolio));
            portfolios.saveCash(userID, newCash);
            orders.saveOrder(order);
        }
        catch (RuntimeException exception) {
            return OrderOutputData.rejected(OrderStatus.SERVICE_UNAVAILABLE);
        }
        return OrderOutputData.filled(order);
    }

    // the holdings in the form OrderPortfolioDataAccessInterface stores them:
    // symbol, quantity, total purchase cost, first purchase time
    private static List<List<Object>> toHoldingsList(Portfolio portfolio) {
        final List<List<Object>> holdings = new ArrayList<List<Object>>();
        for (Holding holding : portfolio.getHoldings()) {
            final List<Object> row = new ArrayList<Object>();
            row.add(holding.symbol());
            row.add(holding.quantity());
            row.add(holding.totalPurchaseCost());
            row.add(holding.firstPurchasedAt());
            holdings.add(row);
        }
        return holdings;
    }
}
