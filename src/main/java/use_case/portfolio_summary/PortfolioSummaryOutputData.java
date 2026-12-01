package use_case.portfolio_summary;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class PortfolioSummaryOutputData {

    public record Row(String symbol, int quantity, Instant purchasedAt,
                      BigDecimal currentValue, Optional<BigDecimal> percentChange) {
    }

    private final PortfolioSummaryStatus status;
    private final List<Row> rows;

    public PortfolioSummaryOutputData(PortfolioSummaryStatus status, List<Row> rows) {
        this.status = status;
        this.rows = List.copyOf(rows);
    }

    public PortfolioSummaryStatus getStatus() {
        return status;
    }

    public boolean isSuccess() {
        return status == PortfolioSummaryStatus.LOADED;
    }

    public List<Row> getRows() {
        return rows;
    }
}
