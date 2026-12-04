package use_case.order.sell;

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

/** Validates and executes a sale of owned whole shares; short selling is unsupported. */
public final class SellOrderInteractor implements SellOrderInputBoundary {
    private final OrderQuoteGateway quotes;
    private final OrderAccountDataAccessInterface orders;
    private final OrderPortfolioDataAccessInterface portfolios;
    private final SellOrderOutputBoundary output;
    private final Clock clock;

    public SellOrderInteractor(OrderQuoteGateway quotes, OrderAccountDataAccessInterface orders,
                               OrderPortfolioDataAccessInterface portfolios,
                               SellOrderOutputBoundary output, Clock clock) {
        this.quotes = Objects.requireNonNull(quotes);
        this.orders = Objects.requireNonNull(orders);
        this.portfolios = Objects.requireNonNull(portfolios);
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
