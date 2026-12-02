package use_case.login;

import entity.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginInteractorTest {
    private final LoginTestSupport.Users users = new LoginTestSupport.Users();
    private final LoginTestSupport.Accounts accounts = new LoginTestSupport.Accounts();
    private final LoginTestSupport.Results results = new LoginTestSupport.Results();
    private final LoginInteractor interactor = new LoginInteractor(
            users, accounts, new LoginTestSupport.Hasher(), results);

    @Test
    void correctPasswordSignsInAndOpensTradingAccountWithDefaultCash() {
        users.create(new User("alice", "Alice", "hashed:secret1"));

        interactor.execute(new LoginInputData(" ALICE ", "secret1"));

        assertEquals(List.of(new LoginOutputData("alice", "Alice")), results.successes);
        assertTrue(results.failures.isEmpty());
        assertEquals(Map.of("alice", new BigDecimal(10000)), accounts.created);
    }

    @Test
    void wrongPasswordAndUnknownUserGiveTheSameMessage() {
        users.create(new User("alice", "Alice", "hashed:secret1"));

        interactor.execute(new LoginInputData("alice", "wrong"));
        interactor.execute(new LoginInputData("bob", "secret1"));

        assertEquals(List.of(LoginInteractor.WRONG_CREDENTIALS, LoginInteractor.WRONG_CREDENTIALS),
                results.failures);
        assertTrue(results.successes.isEmpty());
        assertTrue(accounts.created.isEmpty());
    }

    @Test
    void missingFieldsAreRejected() {
        interactor.execute(new LoginInputData(" ", "secret1"));
        interactor.execute(new LoginInputData("alice", ""));
        interactor.execute(null);

        assertEquals(3, results.failures.size());
        assertTrue(results.successes.isEmpty());
    }

    @Test
    void storageFailureIsReportedInsteadOfThrown() {
        users.fail = true;

        interactor.execute(new LoginInputData("alice", "secret1"));

        assertEquals(List.of(LoginInteractor.SERVICE_UNAVAILABLE), results.failures);
    }
}
