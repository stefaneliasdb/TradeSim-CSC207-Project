package use_case.order.activity;

import entity.Holding;
import entity.Order;
import entity.OrderType;
import org.junit.jupiter.api.Test;
import use_case.order.OrderAccountSnapshot;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class OrderActivityInteractorTest {
    private static final Instant NOW = Instant.parse("2026-12-04T20:00:00Z");

    @Test
    void successGivesThePresenterPlainCashHoldingsAndTrades() {
        final OrderActivityDataAccessInterface dataAccess = userName -> {
            assertEquals("Harris", userName);
            return new OrderActivityDataAccessInterface.OrderActivity(
                    new OrderAccountSnapshot(new BigDecimal("800"),
                            List.of(new Holding("AAPL", 7, new BigDecimal("700"), NOW))),
                    List.of(new Order("o1", "Harris", "AAPL", OrderType.BUY, 2, new BigDecimal("100"), NOW)));
        };
        final List<OrderActivityOutputData> shown = new ArrayList<>();
        final OrderActivityOutputBoundary presenter = new OrderActivityOutputBoundary() {
            @Override
            public void prepareSuccessView(OrderActivityOutputData outputData) {
                shown.add(outputData);
            }

            @Override
            public void prepareFailView(String errorMessage) {
                fail("Use case failure is unexpected.");
            }
        };

        new OrderActivityInteractor(dataAccess, presenter).execute(new OrderActivityInputData("Harris"));

        assertEquals(1, shown.size());
        final OrderActivityOutputData outputData = shown.get(0);
        assertEquals(new BigDecimal("800"), outputData.getCash());
        assertEquals(Map.of("AAPL", 7), outputData.getHoldings());
        assertEquals(List.of(new OrderActivityOutputData.Trade(NOW, "BUY", 2, "AAPL", new BigDecimal("200"))),
                outputData.getTrades());
    }

    @Test
    void readFailureGivesTheFailView() {
        final OrderActivityDataAccessInterface dataAccess = userName -> {
            throw new IllegalStateException("No account");
        };
        final List<String> errors = new ArrayList<>();
        final OrderActivityOutputBoundary presenter = new OrderActivityOutputBoundary() {
            @Override
            public void prepareSuccessView(OrderActivityOutputData outputData) {
                fail("Use case success is unexpected.");
            }

            @Override
            public void prepareFailView(String errorMessage) {
                errors.add(errorMessage);
            }
        };

        new OrderActivityInteractor(dataAccess, presenter).execute(new OrderActivityInputData("Nobody"));

        assertEquals(1, errors.size());
        assertTrue(!errors.get(0).isBlank());
    }
}
