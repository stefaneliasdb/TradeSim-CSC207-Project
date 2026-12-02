package data_access;

import use_case.view_networth.SaveNetworthDataAccessInterface;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalTime;

public class SaveNetworthDataAccessObject implements SaveNetworthDataAccessInterface {
    private final String url;

    public SaveNetworthDataAccessObject() {
        this(NetworthDataConfig.getUrl());
    }

    /** Uses a different database, for example a temporary one in tests. */
    public SaveNetworthDataAccessObject(String url) {
        this.url = url;
        // One row per saved value. Only "id" is the primary key, so a user can have many rows.
        String sql = "CREATE TABLE IF NOT EXISTS userInfo (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "userId TEXT NOT NULL," +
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
    public void saveNetworth(String userId, String userName,
                             LocalTime timePeriod, BigDecimal networth) {
        String sql = "INSERT INTO userInfo (userId, userName, timePeriod, userNetworth) VALUES (?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql);) {
            pstmt.setString(1, userId);
            pstmt.setString(2, userName);
            pstmt.setString(3, timePeriod.toString());
            pstmt.setString(4, networth.toPlainString());

            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
