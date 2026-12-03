package use_case.view_networth;

import entity.Portfolio;

public class SavePortfolioInputData {
    private final String userName;
    private final Portfolio portfolio;

    public SavePortfolioInputData(String userName, Portfolio portfolio) {
        this.userName = userName;
        this.portfolio = portfolio;
    }

    public String getUserName() {
        return userName;
    }

    public Portfolio getPortfolio() {
        return portfolio;
    }
}
