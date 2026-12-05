package interface_adapter.order;

import org.junit.jupiter.api.Test;
import use_case.order.activity.OrderActivityOutputData;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderActivityPresenterTest {

    @Test
    void successFormatsTheAccountIntoTheViewModel() {
        final OrderActivityViewModel viewModel = new OrderActivityViewModel();
        final List<String> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(event -> events.add(event.getPropertyName()));
        final Instant first = Instant.parse("2026-12-04T20:00:00Z");
        final Instant second = first.plusSeconds(60);

        new OrderActivityPresenter(viewModel).prepareSuccessView(new OrderActivityOutputData(
                new BigDecimal("800"), Map.of("MSFT", 1, "AAPL", 7),
                List.of(new OrderActivityOutputData.Trade(first, "BUY", 2, "AAPL", new BigDecimal("200")),
                        new OrderActivityOutputData.Trade(second, "SELL", 1, "AAPL", new BigDecimal("105")))));

        assertEquals(List.of("state"), events);
        final OrderActivityState state = viewModel.getState();
        assertEquals("Cash: USD 800.00", state.cashText());
        assertEquals("Shares: AAPL: 7   |   MSFT: 1", state.holdingsText());
        assertEquals(2, state.trades().size());
        assertTrue(state.trades().get(0).contains("SELL 1 AAPL   USD 105.00"), "newest order first");
        assertTrue(state.trades().get(1).contains("BUY 2 AAPL   USD 200.00"));
    }

    @Test
    void emptyAccountShowsNoShares() {
        final OrderActivityViewModel viewModel = new OrderActivityViewModel();

        new OrderActivityPresenter(viewModel).prepareSuccessView(
                new OrderActivityOutputData(new BigDecimal("10000"), Map.of(), List.of()));

        assertEquals("Shares: none", viewModel.getState().holdingsText());
        assertTrue(viewModel.getState().trades().isEmpty());
    }

    @Test
    void failureTellsTheViewModel() {
        final OrderActivityViewModel viewModel = new OrderActivityViewModel();
        final List<String> events = new ArrayList<>();
        viewModel.addPropertyChangeListener(event -> events.add(event.getPropertyName()));

        new OrderActivityPresenter(viewModel).prepareFailView("The account could not be read.");

        assertEquals(List.of("error"), events);
    }
}
