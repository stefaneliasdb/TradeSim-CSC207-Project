package use_case.view_networth;

public interface ViewNetworthOutputBoundary {
    void prepareNetworthView(ViewNetworthOutputData viewNetworthOutputData);

    void switchToUserHomeView();

    void switchToStockView();
}
