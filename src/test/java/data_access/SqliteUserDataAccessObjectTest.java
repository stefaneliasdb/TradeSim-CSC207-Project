package data_access;

import entity.User;
import entity.UserFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteUserDataAccessObjectTest {
    // Each test gets its own empty folder, so the real accounts database is never touched.
    @TempDir
    Path directory;

    private final UserFactory userFactory = new UserFactory();

    private SqliteUserDataAccessObject openDatabase() {
        return new SqliteUserDataAccessObject(
                "jdbc:sqlite:" + directory.resolve("accounts.db"), userFactory);
    }

    @Test
    void unknownUserDoesNotExist() {
        final SqliteUserDataAccessObject dao = openDatabase();

        assertFalse(dao.existsByName("Paul"));
        assertNull(dao.get("Paul"));
    }

    @Test
    void savedUserCanBeReadBack() {
        final SqliteUserDataAccessObject dao = openDatabase();
        final User paul = userFactory.create("Paul", "password");

        dao.save(paul);

        assertTrue(dao.existsByName("Paul"));
        final User restored = dao.get("Paul");
        assertEquals(paul.getuserId(), restored.getuserId());
        assertEquals("Paul", restored.getUserName());
        assertEquals("password", restored.getPassword());
    }

    @Test
    void savedUserSurvivesReopeningTheDatabaseWithTheSameUserId() {
        final User paul = userFactory.create("Paul", "password");
        openDatabase().save(paul);

        // a new DAO on the same file is what happens the next time the program starts
        final User restored = openDatabase().get("Paul");

        assertEquals(paul.getuserId(), restored.getuserId());
        assertEquals("password", restored.getPassword());
    }

    @Test
    void usersAreKeptApart() {
        final SqliteUserDataAccessObject dao = openDatabase();
        dao.save(userFactory.create("Paul", "password"));
        dao.save(userFactory.create("Jonathan", "abc"));

        assertEquals("password", dao.get("Paul").getPassword());
        assertEquals("abc", dao.get("Jonathan").getPassword());
        assertNotEquals(dao.get("Paul").getuserId(), dao.get("Jonathan").getuserId());
        assertFalse(dao.existsByName("paul"));
    }

    @Test
    void savingAUsernameTwiceIsRejected() {
        final SqliteUserDataAccessObject dao = openDatabase();
        dao.save(userFactory.create("Paul", "password"));

        assertThrows(RuntimeException.class,
                () -> dao.save(userFactory.create("Paul", "other")));
        assertEquals("password", dao.get("Paul").getPassword());
    }

    @Test
    void sqlInAUsernameIsTreatedAsText() {
        final SqliteUserDataAccessObject dao = openDatabase();
        final String oddName = "x' OR '1'='1";
        dao.save(userFactory.create("Paul", "password"));

        assertFalse(dao.existsByName(oddName));

        dao.save(userFactory.create(oddName, "pw"));
        assertEquals("pw", dao.get(oddName).getPassword());
        assertEquals("password", dao.get("Paul").getPassword());
    }
}
