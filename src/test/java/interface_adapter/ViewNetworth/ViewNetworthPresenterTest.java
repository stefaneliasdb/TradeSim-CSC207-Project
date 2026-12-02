package interface_adapter.ViewNetworth;

import interface_adapter.ViewManagerModel;
import org.junit.jupiter.api.Test;
import use_case.view_networth.ViewNetworthOutputData;

import java.math.BigDecimal;
import java.time.LocalTime;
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

        final List<Map<LocalTime, BigDecimal>> shown = new ArrayList<>();
        viewModel.addListener(shown::add);
        final List<String> switchedTo = new ArrayList<>();
        viewManagerModel.addListener(() -> switchedTo.add(viewManagerModel.getCurrentViewName()));

        final Map<LocalTime, BigDecimal> history = Map.of(LocalTime.of(23, 30), new BigDecimal("10000"));
        new ViewNetworthPresenter(viewModel, viewManagerModel)
                .prepareNetworthView(new ViewNetworthOutputData(history));

        assertEquals(List.of(history), shown);
        assertEquals(List.of(ViewNetworthViewModel.VIEW_NAME), switchedTo);
        assertEquals(ViewNetworthViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
    }

    @Test
    void backSwitchesToTheUserHomeView() {
        final ViewManagerModel viewManagerModel = new ViewManagerModel();
        viewManagerModel.setState(ViewNetworthViewModel.VIEW_NAME);
        final List<String> switchedTo = new ArrayList<>();
        viewManagerModel.addListener(() -> switchedTo.add(viewManagerModel.getCurrentViewName()));

        new ViewNetworthPresenter(new ViewNetworthViewModel(), viewManagerModel).switchToUserHomeView();

        assertEquals(List.of(UserHomeViewModel.VIEW_NAME), switchedTo);
    }

    @Test
    void stocksButtonSwitchesToTheStockView() {
        final ViewManagerModel viewManagerModel = new ViewManagerModel();
        viewManagerModel.setState(UserHomeViewModel.VIEW_NAME);

        new ViewNetworthPresenter(new ViewNetworthViewModel(), viewManagerModel).switchToStockView();

        assertEquals(interface_adapter.ViewStockListViewModel.VIEW_NAME, viewManagerModel.getCurrentViewName());
    }
}
