package interface_adapter.ViewNetworth;

import use_case.view_networth.ViewNetworthInputBoundary;
import use_case.view_networth.ViewNetworthInputData;

public class ViewNetworthController {
    private ViewNetworthInputBoundary viewNetworthInterator;

    public ViewNetworthController(ViewNetworthInputBoundary viewNetworthInterator) {
        this.viewNetworthInterator = viewNetworthInterator;
    }

    // triggers by the button on the user home page
    public void execute(String userName) {
        viewNetworthInterator.execute(new ViewNetworthInputData(userName));
    }

    // triggered by the back button on the net worth graph and the Portfolio button in the left panel
    public void switchToUserHomeView() {
        viewNetworthInterator.switchToUserHomeView();
    }

    // triggered by the Stocks button in the left panel
    public void switchToStockView() {
        viewNetworthInterator.switchToStockView();
    }
}
