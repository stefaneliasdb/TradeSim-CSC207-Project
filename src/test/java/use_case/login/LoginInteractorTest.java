package use_case.login;

import data_access.InMemoryUserDataAccessObject;
import entity.UserFactory;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class LoginInteractorTest {

    @Test
    void successTest() {
        final LoginInputData inputData = new LoginInputData("Paul", "password");
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();

        // For the success test, we need to add Paul to the data access repository before we log in.
        userRepository.save(new UserFactory().create("Paul", "password"));

        final AtomicBoolean succeeded = new AtomicBoolean();

        // This creates a successPresenter that tests whether the test case is as we expect.
        final LoginOutputBoundary successPresenter = new LoginOutputBoundary() {
            @Override
            public void prepareSuccessView(LoginOutputData outputData) {
                assertEquals("Paul", outputData.getUsername());
                succeeded.set(true);
            }

            @Override
            public void prepareFailView(String error) {
                fail("Use case failure is unexpected.");
            }

            @Override
            public void switchToSignupView() {
                fail("Switching to the signup view is unexpected.");
            }
        };

        final LoginInputBoundary interactor = new LoginInteractor(userRepository, successPresenter);
        interactor.execute(inputData);

        assertTrue(succeeded.get());
    }

    @Test
    void failurePasswordMismatchTest() {
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();

        // Paul exists, but with a different password than the one in the input data.
        userRepository.save(new UserFactory().create("Paul", "password"));

        assertEquals("Incorrect password for \"Paul\".",
                failureMessage(new LoginInputData("Paul", "wrong"), userRepository));
    }

    @Test
    void failureUserDoesNotExistTest() {
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();
        userRepository.save(new UserFactory().create("Paul", "password"));

        assertEquals("Nobody: Account does not exist.",
                failureMessage(new LoginInputData("Nobody", "password"), userRepository));
        // usernames are case sensitive
        assertEquals("paul: Account does not exist.",
                failureMessage(new LoginInputData("paul", "password"), userRepository));
    }

    @Test
    void switchToSignupViewTest() {
        final AtomicBoolean switched = new AtomicBoolean();

        final LoginOutputBoundary presenter = new LoginOutputBoundary() {
            @Override
            public void prepareSuccessView(LoginOutputData outputData) {
                fail("Use case success is unexpected.");
            }

            @Override
            public void prepareFailView(String error) {
                fail("Use case failure is unexpected.");
            }

            @Override
            public void switchToSignupView() {
                switched.set(true);
            }
        };

        final LoginInputBoundary interactor =
                new LoginInteractor(new InMemoryUserDataAccessObject(), presenter);
        interactor.switchToSignupView();

        assertTrue(switched.get());
    }

    /**
     * Runs the login use case, expecting it to fail.
     * @return the error message that was given to the presenter
     */
    private String failureMessage(LoginInputData inputData,
                                  InMemoryUserDataAccessObject userRepository) {
        final AtomicReference<String> message = new AtomicReference<>();

        final LoginOutputBoundary failurePresenter = new LoginOutputBoundary() {
            @Override
            public void prepareSuccessView(LoginOutputData outputData) {
                fail("Use case success is unexpected.");
            }

            @Override
            public void prepareFailView(String error) {
                message.set(error);
            }

            @Override
            public void switchToSignupView() {
                fail("Switching to the signup view is unexpected.");
            }
        };

        new LoginInteractor(userRepository, failurePresenter).execute(inputData);
        return message.get();
    }
}
