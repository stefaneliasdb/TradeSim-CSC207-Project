package use_case.switch_view;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SwitchViewInteractorTest {

    @Test
    void passesTheViewNameToThePresenter() {
        final List<String> shown = new ArrayList<>();
        final SwitchViewInputBoundary interactor =
                new SwitchViewInteractor(outputData -> shown.add(outputData.getViewName()));

        interactor.execute(new SwitchViewInputData("sign up"));

        assertEquals(List.of("sign up"), shown);
    }
}
