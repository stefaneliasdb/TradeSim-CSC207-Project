package interface_adapter.ViewNetworth;

import java.math.BigDecimal;

public class UserHomeViewState {
    private String userId;
    private String userName = "";
    private BigDecimal networth;
    private String errorMessage = "";

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    /** Returns null until the first net worth has been calculated. */
    public BigDecimal getNetworth() {
        return networth;
    }

    public void setNetworth(BigDecimal networth) {
        this.networth = networth;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
