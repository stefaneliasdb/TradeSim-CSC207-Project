package interface_adapter.portfolio_summary;

import use_case.portfolio_summary.PortfolioSummaryOutputBoundary;
import use_case.portfolio_summary.PortfolioSummaryOutputData;
import use_case.portfolio_summary.PortfolioSummaryStatus;

import java.math.RoundingMode;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class PortfolioSummaryPresenter implements PortfolioSummaryOutputBoundary {
    private static final DateTimeFormatter PURCHASE_DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy")
                    .withZone(ZoneId.systemDefault());

    private final PortfolioSummaryViewModel viewModel;

    public PortfolioSummaryPresenter(PortfolioSummaryViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void present(PortfolioSummaryOutputData result) {
        if (result.isSuccess()) {
            List<PortfolioSummaryViewModel.HoldingRow> rows =
                    new ArrayList<>();
            for (PortfolioSummaryOutputData.Row row : result.getRows()) {
                String percentChange = "N/A";
                if (row.percentChange().isPresent()) {
                    percentChange = row.percentChange().get()
                            .setScale(2, RoundingMode.HALF_UP)
                            .toPlainString() + "%";
                }

                rows.add(new PortfolioSummaryViewModel.HoldingRow(
                        row.symbol(),
                        row.quantity(),
                        PURCHASE_DATE_FORMAT.format(row.purchasedAt()),
                        row.currentValue()
                                .setScale(2, RoundingMode.HALF_UP)
                                .toPlainString(),
                        percentChange
                ));
            }
            String message = "";
            if (rows.isEmpty()) {
                message = "No holdings in this portfolio.";
            }
            viewModel.update(message, rows);
        } else if (result.getStatus()
                == PortfolioSummaryStatus.ACCOUNT_NOT_FOUND) {
            viewModel.update(
                    "Portfolio account not found.", new ArrayList<>());
        } else {
            viewModel.update(
                    "Current prices are unavailable; the portfolio summary could not be loaded.",
                    new ArrayList<>());
        }
    }
}
