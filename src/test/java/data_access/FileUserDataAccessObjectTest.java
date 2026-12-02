package data_access;

import entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileUserDataAccessObjectTest {
    @TempDir
    Path directory;

    @Test
    void savedUserIsFoundByAnyLetterCaseAfterReopening() {
        Path file = directory.resolve("nested").resolve("users.json");
        assertTrue(new FileUserDataAccessObject(file).create(new User("alice", "Alice", "hash")));

        FileUserDataAccessObject reopened = new FileUserDataAccessObject(file);
        User found = reopened.findByName(" ALICE ").orElseThrow();

        assertEquals("alice", found.getuserId());
        assertEquals("Alice", found.getUserName());
        assertEquals("hash", found.getPassword());
        assertTrue(reopened.existsByName("aLiCe"));
        assertEquals("Alice", reopened.findById("alice").orElseThrow().getUserName());
        assertTrue(reopened.findById("bob").isEmpty());
    }

    @Test
    void duplicateUserIsNotSavedAndOriginalIsKept() {
        FileUserDataAccessObject users = new FileUserDataAccessObject(directory.resolve("users.json"));
        users.create(new User("alice", "Alice", "first"));

        assertFalse(users.create(new User("alice", "ALICE", "second")));
        assertEquals("first", users.findByName("alice").orElseThrow().getPassword());
    }

    @Test
    void damagedFileIsReportedAndLeftUnchanged() throws Exception {
        Path file = directory.resolve("users.json");
        Files.writeString(file, "{ not json");
        FileUserDataAccessObject users = new FileUserDataAccessObject(file);

        assertThrows(IllegalStateException.class, () -> users.findByName("alice"));
        assertThrows(IllegalStateException.class, () -> users.create(new User("bob", "bob", "hash")));
        assertEquals("{ not json", Files.readString(file));
    }
}
