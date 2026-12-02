package use_case.login;

import data_access.InMemoryUserDataAccessObject;
import entity.User;
import entity.UserFactory;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class LoginInteractorTest {

    @Test
    void successTest() {
        final LoginInputData inputData = new LoginInputData("Paul", "password");
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();

        // For the success test, we need to add Paul to the data access repository before we log in.
        final User user = new UserFactory().create("Paul", "password");
        userRepository.save(user);

        final AtomicBoolean succeeded = new AtomicBoolean();

        // This creates a successPresenter that tests whether the test case is as we expect.
        final LoginOutputBoundary successPresenter = new LoginOutputBoundary() {
            @Override
            public void prepareSuccessView(LoginOutputData outputData) {
                assertEquals("Paul", outputData.getUsername());
                assertEquals(user.getuserId(), outputData.getUserId());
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
        final LoginInputData inputData = new LoginInputData("Paul", "wrong");
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();

        // Paul exists, but with a different password than the one in the input data.
        userRepository.save(new UserFactory().create("Paul", "password"));

        final AtomicBoolean failed = new AtomicBoolean();

        final LoginOutputBoundary failurePresenter = new LoginOutputBoundary() {
            @Override
            public void prepareSuccessView(LoginOutputData outputData) {
                fail("Use case success is unexpected.");
            }

            @Override
            public void prepareFailView(String error) {
                assertEquals("Incorrect password for \"Paul\".", error);
                failed.set(true);
            }

            @Override
            public void switchToSignupView() {
                fail("Switching to the signup view is unexpected.");
            }
        };

        final LoginInputBoundary interactor = new LoginInteractor(userRepository, failurePresenter);
        interactor.execute(inputData);

        assertTrue(failed.get());
    }

    @Test
    void failureUserDoesNotExistTest() {
        final LoginInputData inputData = new LoginInputData("Paul", "password");

        // Paul is not in the repository, so the login should fail.
        final InMemoryUserDataAccessObject userRepository = new InMemoryUserDataAccessObject();

        final AtomicBoolean failed = new AtomicBoolean();

        final LoginOutputBoundary failurePresenter = new LoginOutputBoundary() {
            @Override
            public void prepareSuccessView(LoginOutputData outputData) {
                fail("Use case success is unexpected.");
            }

            @Override
            public void prepareFailView(String error) {
                assertEquals("Paul: Account does not exist.", error);
                failed.set(true);
            }

            @Override
            public void switchToSignupView() {
                fail("Switching to the signup view is unexpected.");
            }
        };

        final LoginInputBoundary interactor = new LoginInteractor(userRepository, failurePresenter);
        interactor.execute(inputData);

        assertTrue(failed.get());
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
}
