package use_case.portfolio_summary;

import entity.Holding;
import entity.User;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PortfolioSummaryInteractor implements PortfolioSummaryInputBoundary {
    private final PortfolioSummaryUserDataAccessInterface users;
    private final PortfolioSummaryStockDataAccessInterface stocks;
    private final PortfolioSummaryOutputBoundary output;

    public PortfolioSummaryInteractor(PortfolioSummaryUserDataAccessInterface users,
                                      PortfolioSummaryStockDataAccessInterface stocks,
                                      PortfolioSummaryOutputBoundary output) {
        this.users = users;
        this.stocks = stocks;
        this.output = output;
    }

    @Override
    public void execute(PortfolioSummaryInputData input) {
        if (input == null || input.userID() == null || input.userID().isBlank()) {
            output.present(new PortfolioSummaryOutputData(
                    PortfolioSummaryStatus.ACCOUNT_NOT_FOUND,
                    new ArrayList<>()));
            return;
        }

        Optional<User> userResult = users.findById(input.userID());
        if (userResult.isEmpty()) {
            output.present(new PortfolioSummaryOutputData(
                    PortfolioSummaryStatus.ACCOUNT_NOT_FOUND,
                    new ArrayList<>()));
            return;
        }

        User user = userResult.get();
        List<PortfolioSummaryOutputData.Row> rows = new ArrayList<>();
        for (Holding holding : user.getPortfolio().getHoldings()) {
            Optional<BigDecimal> priceResult = stocks.findPrice(holding.symbol());
            if (priceResult.isEmpty()) {
                output.present(new PortfolioSummaryOutputData(
                        PortfolioSummaryStatus.QUOTE_UNAVAILABLE,
                        new ArrayList<>()));
                return;
            }

            BigDecimal currentValue = priceResult.get()
                    .multiply(BigDecimal.valueOf(holding.quantity()));
            Optional<BigDecimal> percentChange =
                    calculatePercentChange(
                            currentValue, holding.costBasis());
            rows.add(new PortfolioSummaryOutputData.Row(
                    holding.symbol(),
                    holding.quantity(),
                    holding.firstPurchasedAt(),
                    currentValue,
                    percentChange));
        }

        output.present(new PortfolioSummaryOutputData(
                PortfolioSummaryStatus.LOADED, rows));
    }

    private static Optional<BigDecimal> calculatePercentChange(
            BigDecimal currentValue, BigDecimal totalPurchaseCost) {
        if (totalPurchaseCost.signum() == 0) {
            return Optional.empty();
        }

        BigDecimal difference = currentValue.subtract(totalPurchaseCost);
        BigDecimal differenceAsPercent =
                difference.multiply(BigDecimal.valueOf(100));
        BigDecimal roundedPercentChange = differenceAsPercent.divide(
                totalPurchaseCost, 2, RoundingMode.HALF_UP);
        return Optional.of(roundedPercentChange);
    }
}
