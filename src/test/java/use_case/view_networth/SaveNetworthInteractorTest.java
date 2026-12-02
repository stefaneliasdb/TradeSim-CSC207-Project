package use_case.view_networth;

import entity.Portfolio;
import entity.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveNetworthInteractorTest {
    private final List<BigDecimal> saved = new ArrayList<>();
    private final List<SaveNetworthOutputData> successes = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();
    private final SaveNetworthDataAccessInterface history =
            (userId, userName, time, networth) -> saved.add(networth);
    private final SaveNetworthOutputBoundary output = new SaveNetworthOutputBoundary() {
        @Override
        public void prepareSuccessView(SaveNetworthOutputData outputData) {
            successes.add(outputData);
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failures.add(errorMessage);
        }
    };

    private static User aliceWithShares() {
        User user = new User("alice", "Alice", "hash");
        user.updateCash(new BigDecimal("-9000"));
        Portfolio portfolio = new Portfolio();
        portfolio.addShares("AAPL", 2, new BigDecimal("100"), Instant.parse("2026-11-01T00:00:00Z"));
        portfolio.addShares("MSFT", 1, new BigDecimal("300"), Instant.parse("2026-11-01T00:00:00Z"));
        user.setPortfolio(portfolio);
        return user;
    }

    @Test
    void networthIsCashPlusMarketValueOfEveryHolding() {
        Map<String, BigDecimal> prices = Map.of("AAPL", new BigDecimal("150"), "MSFT", new BigDecimal("310"));
        SaveNetworthInteractor interactor = new SaveNetworthInteractor(history,
                userId -> aliceWithShares(), symbol -> Optional.ofNullable(prices.get(symbol)), output);

        interactor.saveOnce("alice");

        // 1000 cash + 2 x 150 + 1 x 310
        assertEquals(List.of(new BigDecimal("1610")), saved);
        assertEquals(new SaveNetworthOutputData("alice", "Alice", new BigDecimal("1610")), successes.get(0));
        assertTrue(failures.isEmpty());
    }

    @Test
    void missingPriceOrUserSavesNothing() {
        SaveNetworthInteractor noPrice = new SaveNetworthInteractor(history,
                userId -> aliceWithShares(), symbol -> Optional.empty(), output);
        SaveNetworthInteractor noUser = new SaveNetworthInteractor(history,
                userId -> null, symbol -> Optional.of(BigDecimal.ONE), output);

        noPrice.saveOnce("alice");
        noUser.saveOnce("alice");

        assertTrue(saved.isEmpty());
        assertTrue(successes.isEmpty());
        assertEquals(2, failures.size());
    }

    @Test
    void marketErrorIsReportedAndDoesNotStopLaterSaves() {
        SaveNetworthInteractor interactor = new SaveNetworthInteractor(history,
                userId -> aliceWithShares(), symbol -> {
                    throw new IllegalStateException("rate limit");
                }, output);

        interactor.saveOnce("alice");

        assertEquals(1, failures.size());
        assertTrue(failures.get(0).contains("rate limit"));
    }

    @Test
    void executeSavesRightAwayAndStopEndsTheTimer() throws Exception {
        CountDownLatch firstSave = new CountDownLatch(1);
        List<LocalTime> times = new ArrayList<>();
        SaveNetworthInteractor interactor = new SaveNetworthInteractor((userId, userName, time, networth) -> {
            times.add(time);
            firstSave.countDown();
        }, userId -> new User("alice", "Alice", "hash") {
            @Override
            public Portfolio getPortfolio() {
                return new Portfolio();
            }
        }, symbol -> Optional.empty(), output);

        interactor.execute(new SaveNetworthInputData("alice"));
        assertTrue(firstSave.await(5, TimeUnit.SECONDS));
        interactor.stop();
        interactor.stop();
        assertEquals(1, times.size());
    }
}
