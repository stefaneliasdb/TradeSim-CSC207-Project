package data_access;

import use_case.view_networth.SaveNetworthDataAccessInterface;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;

public class SaveNetworthDataAccessObject implements SaveNetworthDataAccessInterface {
    private final String url = NetworthDataConfig.getUrl();

    public SaveNetworthDataAccessObject() {
        String sql = "CREATE TABLE IF NOT EXISTS userInfo (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "userName TEXT NOT NULL," +
                "timePeriod TEXT NOT NULL," +
                "userNetworth TEXT NOT NULL )";
        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public void saveNetworth(String userName, LocalDateTime timePeriod, BigDecimal networth) {
        String sql = "INSERT INTO userInfo (userName, timePeriod, userNetworth) VALUES (?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql);) {
            pstmt.setString(1, userName);
            pstmt.setString(2, timePeriod.toString());
            pstmt.setString(3, networth.toString());

            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}

// Notes: each time you log out, you lose your portfolio (MVP only saves your networth while App is open)
