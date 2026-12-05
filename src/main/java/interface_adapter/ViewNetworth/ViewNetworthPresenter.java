package interface_adapter.ViewNetworth;

import interface_adapter.ViewManagerModel;
import use_case.view_networth.ViewNetworthOutputBoundary;
import use_case.view_networth.ViewNetworthOutputData;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public class ViewNetworthPresenter implements ViewNetworthOutputBoundary {
    private ViewNetworthViewModel viewNetWorthViewModel;
    private ViewManagerModel viewManagerModel;

    public ViewNetworthPresenter(ViewNetworthViewModel viewNetWorthViewModel,
                                 ViewManagerModel viewManagerModel) {
        this.viewNetWorthViewModel = viewNetWorthViewModel;
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareNetworthView(ViewNetworthOutputData viewNetworthOutputData) {
        Map<LocalDateTime, BigDecimal> networthHistory = viewNetworthOutputData.getNetworthHistory();
        viewNetWorthViewModel.setNetworthHistory(networthHistory);
        viewNetWorthViewModel.firePropertyChanged();

        // switch from the user home view to the net worth graph
        viewManagerModel.setState(ViewNetworthViewModel.VIEW_NAME);
        viewManagerModel.notifyViewChanged();
    }
}
