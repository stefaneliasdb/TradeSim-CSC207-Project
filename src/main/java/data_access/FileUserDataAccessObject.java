package data_access;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import entity.User;
import use_case.login.UserAccountDataAccessInterface;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Saves user accounts (ID, username and password hash) in a JSON file.
 * Cash, shares and orders are kept by the trading account store, not here.
 */
public final class FileUserDataAccessObject implements UserAccountDataAccessInterface {
    private record StoredUser(String userId, String username, String passwordHash) {
    }

    private static final Type USERS_TYPE = new TypeToken<Map<String, StoredUser>>() { }.getType();
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;

    public FileUserDataAccessObject(Path file) {
        Objects.requireNonNull(file);
        try {
            Path absolute = file.toAbsolutePath().normalize();
            Files.createDirectories(absolute.getParent());
            this.file = absolute;
        }
        catch (IOException exception) {
            throw new UncheckedIOException("Cannot open the user account directory.", exception);
        }
    }

    /** User IDs are lower-case usernames, so lookups ignore letter case. */
    private static String idFor(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public synchronized boolean existsByName(String username) {
        return read().containsKey(idFor(username));
    }

    @Override
    public synchronized Optional<User> findByName(String username) {
        return findById(idFor(username));
    }

    /** Finds a user by stored ID, for parts of the app that only know the signed-in user's ID. */
    public synchronized Optional<User> findById(String userId) {
        if (userId == null) {
            return Optional.empty();
        }
        StoredUser stored = read().get(userId);
        if (stored == null) {
            return Optional.empty();
        }
        return Optional.of(new User(stored.userId(), stored.username(), stored.passwordHash()));
    }

    @Override
    public synchronized boolean create(User user) {
        Objects.requireNonNull(user);
        Map<String, StoredUser> users = read();
        if (users.containsKey(user.getuserId()) || users.containsKey(idFor(user.getUserName()))) {
            return false;
        }
        users.put(user.getuserId(), new StoredUser(user.getuserId(), user.getUserName(), user.getPassword()));
        write(users);
        return true;
    }

    private Map<String, StoredUser> read() {
        if (Files.notExists(file)) {
            return new HashMap<>();
        }
        try {
            Map<String, StoredUser> users = JSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), USERS_TYPE);
            if (users == null) {
                return new HashMap<>();
            }
            for (Map.Entry<String, StoredUser> entry : users.entrySet()) {
                StoredUser value = entry.getValue();
                if (value == null || value.userId() == null || !value.userId().equals(entry.getKey())
                        || value.username() == null || value.passwordHash() == null) {
                    throw new IllegalStateException("User account file is invalid; it was left unchanged.");
                }
            }
            return new HashMap<>(users);
        }
        catch (IOException exception) {
            throw new UncheckedIOException("Cannot read the user accounts.", exception);
        }
        catch (com.google.gson.JsonParseException exception) {
            throw new IllegalStateException("User account file is invalid; it was left unchanged.", exception);
        }
    }

    private void write(Map<String, StoredUser> users) {
        Path temporary = null;
        try {
            temporary = Files.createTempFile(file.getParent(), file.getFileName() + ".", ".tmp");
            Files.writeString(temporary, JSON.toJson(users, USERS_TYPE), StandardCharsets.UTF_8);
            // Replace the whole file at once so a crash cannot leave half-written accounts.
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            temporary = null;
        }
        catch (IOException exception) {
            throw new UncheckedIOException("Cannot save the user accounts.", exception);
        }
        finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                }
                catch (IOException ignored) {
                    // Only cleanup; the original file is unchanged.
                }
            }
        }
    }
}
