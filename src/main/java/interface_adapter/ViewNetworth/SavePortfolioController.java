package interface_adapter.ViewNetworth;

import entity.Portfolio;
import use_case.view_networth.SavePortfolioInputBoundary;
import use_case.view_networth.SavePortfolioInputData;

public class SavePortfolioController {
    private final SavePortfolioInputBoundary savePortfolioInteractor;

    public SavePortfolioController(SavePortfolioInputBoundary savePortfolioInputBoundary) {
        this.savePortfolioInteractor = savePortfolioInputBoundary;
    }

    public void execute(String userName, Portfolio portfolio) {
        savePortfolioInteractor.execute(
                new SavePortfolioInputData(userName, portfolio)
        );
    }
}
