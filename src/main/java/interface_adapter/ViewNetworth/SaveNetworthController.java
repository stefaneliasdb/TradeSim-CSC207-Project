package interface_adapter.ViewNetworth;

import use_case.view_networth.SaveNetworthInputBoundary;
import use_case.view_networth.SaveNetworthInputData;

public class SaveNetworthController {
    private SaveNetworthInputBoundary saveNetworthInteractor;

    public SaveNetworthController(SaveNetworthInputBoundary saveNetworthInputBoundary) {
        this.saveNetworthInteractor = saveNetworthInputBoundary;
    }

    // triggered by the login view once a login completes
    public void execute(String userName) {
        saveNetworthInteractor.execute(
                new SaveNetworthInputData(userName)
        );
    }
}
