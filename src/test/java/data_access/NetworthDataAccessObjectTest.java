package data_access;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworthDataAccessObjectTest {
    @TempDir
    Path directory;

    @Test
    void savedValuesAreReadBackInOrderForThatUserOnly() {
        String url = "jdbc:sqlite:" + directory.resolve("networth.db");
        SaveNetworthDataAccessObject save = new SaveNetworthDataAccessObject(url);
        // Opening the database again must not fail now that the table exists.
        new SaveNetworthDataAccessObject(url);

        save.saveNetworth("alice", "Alice", LocalTime.of(10, 0), new BigDecimal("10000.00"));
        save.saveNetworth("bob", "Bob", LocalTime.of(10, 0, 30), new BigDecimal("50.00"));
        save.saveNetworth("alice", "Alice", LocalTime.of(10, 1), new BigDecimal("10025.50"));

        Map<LocalTime, BigDecimal> history = new ViewNetworthDataAccessObject(url).getHistory("alice");
        assertEquals(List.of(LocalTime.of(10, 0), LocalTime.of(10, 1)), List.copyOf(history.keySet()));
        assertEquals(new BigDecimal("10025.50"), history.get(LocalTime.of(10, 1)));
        assertTrue(new ViewNetworthDataAccessObject(url).getHistory("carol").isEmpty());
    }
}
