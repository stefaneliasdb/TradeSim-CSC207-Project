package data_access;

import entity.User;
import use_case.view_networth.ViewNetworthDataAccessInterface;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ViewNetworthDataAccessObject implements ViewNetworthDataAccessInterface {

    private final String url = NetworthDataConfig.getUrl();

    @Override
    public Map<LocalDateTime, BigDecimal> getHistory(String userName) {
        Map<LocalDateTime, BigDecimal> networthHistory = new LinkedHashMap<>();
        String sql = "SELECT timePeriod, userNetworth FROM userInfo WHERE userName = ? ORDER BY id ASC";

        try (Connection conn = DriverManager.getConnection(url);
            PreparedStatement pstmt = conn.prepareStatement(sql);) {

            pstmt.setString(1, userName);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    final LocalDateTime timePeriod;
                    try {
                        timePeriod = LocalDateTime.parse(rs.getString("timePeriod"));
                    }
                    catch (DateTimeParseException exception) {
                        // rows saved before dates were recorded only have a time, so they cannot be placed
                        continue;
                    }
                    BigDecimal networth = new BigDecimal(rs.getString("userNetworth"));
                    networthHistory.put(timePeriod, networth);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return networthHistory;
    }
}
