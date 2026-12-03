package entity;
import java.math.BigDecimal;

public class User {
    private static final BigDecimal DEFAULT = new BigDecimal(10000);
    private BigDecimal userCash = DEFAULT;
    // need to implement constant such as DEFAULT
    private Portfolio portfolio;
    private String userName;
    private String password;


    public User(String userName, String password) {
        this.userName = userName;
        this.password = password;
    }

    public String getUserName() {
        return userName;
    }

    public String getPassword() {
        return password;
    }

    public Portfolio getPortfolio() {
        return portfolio;
    }

    public BigDecimal getUserCash() {
        return userCash;
    }

    public void setPortfolio(Portfolio portfolio) {this.portfolio = portfolio;}

    /**
     *
     * @param amount the amount of cash to be added or subtracted
     * @throws IllegalArgumentException if amount is null
     */
    public void updateCash(BigDecimal amount) {
        if (amount != null) {
            this.userCash = this.userCash.add(amount);
        } else {
            throw new IllegalArgumentException("Amount is null");
        }

    }
}
