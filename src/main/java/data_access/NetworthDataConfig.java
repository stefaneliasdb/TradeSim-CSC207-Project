package data_access;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class NetworthDataConfig {
    // Kept next to the other saved TradeSim data, outside the project folder, so it is never committed.
    static final Path DATABASE = Path.of(System.getProperty("user.home"), ".tradesim", "userInfo.db");

    public static String getUrl() {
        try {
            Files.createDirectories(DATABASE.getParent());
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot create the TradeSim data folder.", exception);
        }
        return "jdbc:sqlite:" + DATABASE;
    }
}
