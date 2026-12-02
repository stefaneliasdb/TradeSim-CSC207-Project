package data_access;

import entity.User;
import entity.UserFactory;
import use_case.login.LoginUserDataAccessInterface;
import use_case.signup.SignupUserDataAccessInterface;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * DAO for user accounts implemented using a SQLite database to persist the data.
 * The accounts live in their own database file, separate from the net worth data.
 */
public class SqliteUserDataAccessObject implements SignupUserDataAccessInterface,
                                                   LoginUserDataAccessInterface {

    private final String url;
    private final UserFactory userFactory;

    /**
     * Construct this DAO for saving to and reading from a SQLite database.
     * @param url the JDBC url of the database, for example "jdbc:sqlite:accounts.db"
     * @param userFactory factory for creating user objects
     * @throws RuntimeException if there is an SQLException when accessing the database
     */
    public SqliteUserDataAccessObject(String url, UserFactory userFactory) {
        this.url = url;
        this.userFactory = userFactory;

        final String sql = "CREATE TABLE IF NOT EXISTS accounts ("
                + "userId TEXT PRIMARY KEY,"
                + "userName TEXT NOT NULL UNIQUE,"
                + "password TEXT NOT NULL)";
        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
        catch (SQLException ex) {
            throw new RuntimeException(ex);
        }
    }

    @Override
    public void save(User user) {
        final String sql = "INSERT INTO accounts (userId, userName, password) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, user.getuserId());
            pstmt.setString(2, user.getUserName());
            pstmt.setString(3, user.getPassword());
            pstmt.executeUpdate();
        }
        catch (SQLException ex) {
            throw new RuntimeException(ex);
        }
    }

    @Override
    public User get(String username) {
        final String sql = "SELECT userId, userName, password FROM accounts WHERE userName = ?";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return userFactory.create(
                            rs.getString("userId"),
                            rs.getString("userName"),
                            rs.getString("password"));
                }
            }
        }
        catch (SQLException ex) {
            throw new RuntimeException(ex);
        }
        return null;
    }

    @Override
    public boolean existsByName(String username) {
        return get(username) != null;
    }
}
