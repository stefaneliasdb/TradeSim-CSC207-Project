package use_case.order;

import entity.Holding;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** The cash and holdings used to validate a trade. */
public record OrderAccountSnapshot(BigDecimal cash, List<Holding> holdings) {
    public OrderAccountSnapshot {
        Objects.requireNonNull(cash);
        holdings = List.copyOf(holdings);
    }
}
