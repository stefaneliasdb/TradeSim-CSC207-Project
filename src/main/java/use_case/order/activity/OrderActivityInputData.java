package use_case.order.activity;

/**
 * The Input Data for the Order Activity Use Case.
 */
public class OrderActivityInputData {

    private final String userName;

    public OrderActivityInputData(String userName) {
        this.userName = userName;
    }

    String getUserName() {
        return userName;
    }
}
