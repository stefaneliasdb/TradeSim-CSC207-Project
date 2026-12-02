package use_case.login;

import entity.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignupInteractorTest {
    private final LoginTestSupport.Users users = new LoginTestSupport.Users();
    private final LoginTestSupport.Accounts accounts = new LoginTestSupport.Accounts();
    private final LoginTestSupport.Results results = new LoginTestSupport.Results();
    private final SignupInteractor interactor = new SignupInteractor(
            users, accounts, new LoginTestSupport.Hasher(), results);

    @Test
    void newUserIsSavedWithHashedPasswordAndSignedIn() {
        interactor.execute(new SignupInputData(" Alice ", "secret1", "secret1"));

        assertEquals(List.of(new LoginOutputData("alice", "Alice")), results.successes);
        User saved = users.byId.get("alice");
        assertEquals("Alice", saved.getUserName());
        assertEquals("hashed:secret1", saved.getPassword());
        assertEquals(Map.of("alice", new BigDecimal(10000)), accounts.created);
    }

    @Test
    void usernameIsTakenRegardlessOfLetterCase() {
        users.create(new User("alice", "Alice", "hashed:secret1"));

        interactor.execute(new SignupInputData("ALICE", "another1", "another1"));

        assertEquals(List.of("That username is already taken."), results.failures);
        assertEquals("hashed:secret1", users.byId.get("alice").getPassword());
    }

    @Test
    void invalidDetailsAreRejectedWithoutSaving() {
        interactor.execute(new SignupInputData("al", "secret1", "secret1"));
        interactor.execute(new SignupInputData("has space", "secret1", "secret1"));
        interactor.execute(new SignupInputData("alice", "short", "short"));
        interactor.execute(new SignupInputData("alice", "secret1", "secret2"));

        assertEquals(4, results.failures.size());
        assertTrue(results.successes.isEmpty());
        assertTrue(users.byId.isEmpty());
        assertTrue(accounts.created.isEmpty());
    }

    @Test
    void storageFailureIsReportedInsteadOfThrown() {
        users.fail = true;

        interactor.execute(new SignupInputData("alice", "secret1", "secret1"));

        assertEquals(List.of(LoginInteractor.SERVICE_UNAVAILABLE), results.failures);
    }
}
