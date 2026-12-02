package interface_adapter.ViewNetworth;

import use_case.view_networth.SaveNetworthInputBoundary;
import use_case.view_networth.SaveNetworthInputData;

public class SaveNetworthController {
    private SaveNetworthInputBoundary saveNetworthInteractor;

    public SaveNetworthController(SaveNetworthInputBoundary saveNetworthInputBoundary) {
        this.saveNetworthInteractor = saveNetworthInputBoundary;
    }

    /** Starts saving net worth for the user who just logged in. */
    public void execute(String userId) {
        saveNetworthInteractor.execute(
                new SaveNetworthInputData(userId)
        );
    }

    /** Stops saving, called when the user logs out. */
    public void stop() {
        saveNetworthInteractor.stop();
    }
}
