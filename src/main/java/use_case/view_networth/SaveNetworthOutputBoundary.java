package use_case.view_networth;

public interface SaveNetworthOutputBoundary {
    void prepareSuccessView(SaveNetworthOutputData outputData);

    void prepareFailView(String errorMessage);
}
