package use_case.view_networth;

public interface SaveNetworthOutputBoundary {
    /**
     * Called each time the user's net worth has been calculated and saved.
     * @param saveNetworthOutputData the user and their current net worth
     */
    void prepareSuccessView(SaveNetworthOutputData saveNetworthOutputData);
}
