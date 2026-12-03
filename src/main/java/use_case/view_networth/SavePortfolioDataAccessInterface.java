package use_case.view_networth;

import entity.Portfolio;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface SavePortfolioDataAccessInterface {

    void savePortfolio(String userName, List<List<Object>> holdings);
    boolean hasPortfolio(String userName);
    void saveCash(String userName, BigDecimal cash);
    BigDecimal getCash(String userName);
    Portfolio getPortfolio(String userName);

}
