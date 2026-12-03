package interface_adapter.ViewNetworth;

import org.junit.jupiter.api.Test;
import use_case.view_networth.SaveNetworthOutputData;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SaveNetworthPresenterTest {

    @Test
    void putsTheUsernameAndNetworthOnTheUserHomeViewModel() {
        final UserHomeViewModel viewModel = new UserHomeViewModel();
        final AtomicInteger notified = new AtomicInteger();
        viewModel.addListener(notified::incrementAndGet);

        new SaveNetworthPresenter(viewModel)
                .prepareSuccessView(new SaveNetworthOutputData("Harris", new BigDecimal("11642.00")));

        assertEquals("Harris", viewModel.getState().getUserName());
        assertEquals(new BigDecimal("11642.00"), viewModel.getState().getNetworth());
        assertEquals(1, notified.get());
    }
}
