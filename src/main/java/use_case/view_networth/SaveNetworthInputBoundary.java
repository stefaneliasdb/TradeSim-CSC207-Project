package use_case.view_networth;

public interface SaveNetworthInputBoundary {
    /** Starts saving the user's net worth on a timer. Any earlier timer is stopped first. */
    void execute(SaveNetworthInputData saveNetworthInputData);

    /** Stops the timer, for example when the user logs out. */
    void stop();
}
