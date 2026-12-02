package use_case.signup;

import data_access.InMemoryUserDataAccessObject;
import entity.UserFactory;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class SignupInteractorTest {

    @Test
    void successTest() {
        final SignupInputData inputData = new SignupInputData("Paul", "password", "password");
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();

        final AtomicBoolean succeeded = new AtomicBoolean();

        // This creates a successPresenter that tests whether the test case is as we expect.
        final SignupOutputBoundary successPresenter = new SignupOutputBoundary() {
            @Override
            public void prepareSuccessView(SignupOutputData user) {
                // 2 things to check: the output data is correct, and the user has been created in the DAO.
                assertEquals("Paul", user.getUsername());
                assertTrue(userRepository.existsByName("Paul"));
                assertEquals("password", userRepository.get("Paul").getPassword());
                succeeded.set(true);
            }

            @Override
            public void prepareFailView(String error) {
                fail("Use case failure is unexpected.");
            }

            @Override
            public void switchToLoginView() {
                fail("Switching to the login view is unexpected.");
            }
        };

        final SignupInputBoundary interactor =
                new SignupInteractor(userRepository, successPresenter, new UserFactory());
        interactor.execute(inputData);

        assertTrue(succeeded.get());
    }

    @Test
    void failurePasswordMismatchTest() {
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();

        assertEquals("Passwords don't match.",
                failureMessage(new SignupInputData("Paul", "password", "wrong"), userRepository));
        assertFalse(userRepository.existsByName("Paul"));
    }

    @Test
    void failureUserExistsTest() {
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();

        // Add Paul to the repo so that when we check later they already exist
        userRepository.save(new UserFactory().create("Paul", "pwd"));

        assertEquals("User already exists.",
                failureMessage(new SignupInputData("Paul", "password", "password"), userRepository));
        // the existing account is left as it was
        assertEquals("pwd", userRepository.get("Paul").getPassword());
    }

    @Test
    void failureEmptyPasswordTest() {
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();

        assertEquals("Password cannot be empty.",
                failureMessage(new SignupInputData("Paul", "", ""), userRepository));
        assertFalse(userRepository.existsByName("Paul"));
    }

    @Test
    void failureEmptyUsernameTest() {
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();

        assertEquals("Username cannot be empty.",
                failureMessage(new SignupInputData("", "password", "password"), userRepository));
        assertEquals("Username cannot be empty.",
                failureMessage(new SignupInputData("   ", "password", "password"), userRepository));
        assertFalse(userRepository.existsByName(""));
        assertFalse(userRepository.existsByName("   "));
    }

    @Test
    void switchToLoginViewTest() {
        final AtomicBoolean switched = new AtomicBoolean();

        final SignupOutputBoundary presenter = new SignupOutputBoundary() {
            @Override
            public void prepareSuccessView(SignupOutputData user) {
                fail("Use case success is unexpected.");
            }

            @Override
            public void prepareFailView(String error) {
                fail("Use case failure is unexpected.");
            }

            @Override
            public void switchToLoginView() {
                switched.set(true);
            }
        };

        final SignupInputBoundary interactor = new SignupInteractor(
                new InMemoryUserDataAccessObject(), presenter, new UserFactory());
        interactor.switchToLoginView();

        assertTrue(switched.get());
    }

    /**
     * Runs the signup use case, expecting it to fail.
     * @return the error message that was given to the presenter
     */
    private String failureMessage(SignupInputData inputData,
                                  InMemoryUserDataAccessObject userRepository) {
        final AtomicReference<String> message = new AtomicReference<>();

        // This creates a presenter that tests whether the test case is as we expect.
        final SignupOutputBoundary failurePresenter = new SignupOutputBoundary() {
            @Override
            public void prepareSuccessView(SignupOutputData user) {
                // this should never be reached since the test case should fail
                fail("Use case success is unexpected.");
            }

            @Override
            public void prepareFailView(String error) {
                message.set(error);
            }

            @Override
            public void switchToLoginView() {
                fail("Switching to the login view is unexpected.");
            }
        };

        final SignupInputBoundary interactor =
                new SignupInteractor(userRepository, failurePresenter, new UserFactory());
        interactor.execute(inputData);

        return message.get();
    }
}
