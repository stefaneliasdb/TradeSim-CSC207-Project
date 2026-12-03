package use_case.view_networth;

public interface ViewNetworthInputBoundary {

    void execute(ViewNetworthInputData viewNetworthInputData);

    void switchToUserHomeView();

    void switchToStockView();
}
