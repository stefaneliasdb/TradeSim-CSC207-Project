package use_case.login;

/** Turns passwords into stored hashes and checks typed passwords against them. */
public interface PasswordHasher {
    String hash(String password);

    boolean matches(String password, String storedHash);
}
