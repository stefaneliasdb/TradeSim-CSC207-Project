package use_case.view_networth;

import entity.Portfolio;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface SavePortfolioDataAccessInterface {

    void savePortfolio(String userId, List<List<Object>> holdings);
    Portfolio getPortfolio(String userId);

}
