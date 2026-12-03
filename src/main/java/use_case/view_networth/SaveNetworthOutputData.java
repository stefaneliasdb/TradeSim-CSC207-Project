package use_case.view_networth;

import java.math.BigDecimal;

public class SaveNetworthOutputData {
    private final String userName;
    private final BigDecimal networth;

    public SaveNetworthOutputData(String userName, BigDecimal networth) {
        this.userName = userName;
        this.networth = networth;
    }

    public String getUserName() {
        return userName;
    }

    public BigDecimal getNetworth() {
        return networth;
    }
}
