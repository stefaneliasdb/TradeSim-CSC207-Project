package data_access;

import entity.User;
import use_case.view_networth.SaveNetworthDataAccessInterface;
import use_case.view_networth.SavePortfolioDataAccessInterface;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalTime;

public class SaveNetworthDataAccessObject implements SaveNetworthDataAccessInterface {
    private final String url = NetworthDataConfig.getUrl();
    private SavePortfolioDataAccessObject savePortfolioDataAccessObject;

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
    public void saveNetworth(String userName, LocalTime timePeriod, BigDecimal networth) {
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

    public void setPortfolioDataAccessObject (SavePortfolioDataAccessObject savePortfolioDataAccessObject) {
        this.savePortfolioDataAccessObject = savePortfolioDataAccessObject;
    }
}

// Notes: each time you log out, you lose your portfolio (MVP only saves your networth while App is open)
