package interface_adapter.ViewNetworth;

import java.math.BigDecimal;

public class UserHomeViewState {
    private String userName = "";
    private BigDecimal networth;

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public BigDecimal getNetworth() {
        return networth;
    }

    public void setNetworth(BigDecimal networth) {
        this.networth = networth;
    }
}
