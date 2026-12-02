package data_access;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Pbkdf2PasswordHasherTest {
    private final Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();

    @Test
    void hashMatchesOnlyTheOriginalPassword() {
        String hash = hasher.hash("secret1");

        assertFalse(hash.contains("secret1"));
        assertTrue(hasher.matches("secret1", hash));
        assertFalse(hasher.matches("secret2", hash));
    }

    @Test
    void samePasswordGetsADifferentSaltEachTime() {
        assertNotEquals(hasher.hash("secret1"), hasher.hash("secret1"));
    }

    @Test
    void malformedStoredValuesNeverMatch() {
        assertFalse(hasher.matches("secret1", null));
        assertFalse(hasher.matches("secret1", "secret1"));
        assertFalse(hasher.matches("secret1", "pbkdf2-sha256:abc:def:ghi"));
        assertFalse(hasher.matches("secret1", "pbkdf2-sha256:0:AAAA:AAAA"));
    }
}
