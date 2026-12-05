package interface_adapter.ViewNetworth;

import interface_adapter.ViewManagerModel;
import org.junit.jupiter.api.Test;
import use_case.view_networth.ViewNetworthOutputData;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ViewNetworthPresenterTest {

    @Test
    void showsTheHistoryAndSwitchesToTheNetworthView() {
        final ViewNetworthViewModel viewModel = new ViewNetworthViewModel();
        final ViewManagerModel viewManagerModel = new ViewManagerModel();
        viewManagerModel.setState(UserHomeViewModel.VIEW_NAME);

        final List<Map<LocalDateTime, BigDecimal>> shown = new ArrayList<>();
        viewModel.addListener(shown::add);
        final List<String> switchedTo = new ArrayList<>();
        viewManagerModel.addListener(() -> switchedTo.add(viewManagerModel.getCurrentViewName()));

        final Map<LocalDateTime, BigDecimal> history = Map.of(LocalDateTime.of(2026, 12, 4, 23, 30), new BigDecimal("10000"));
        new ViewNetworthPresenter(viewModel, viewManagerModel)
                .prepareNetworthView(new ViewNetworthOutputData(history));

        assertEquals(List.of(history), shown);
        assertEquals(List.of(ViewNetworthViewModel.VIEW_NAME), switchedTo);
        assertEquals(ViewNetworthViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
    }
}
