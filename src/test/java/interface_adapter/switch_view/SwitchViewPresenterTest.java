package interface_adapter.switch_view;

import interface_adapter.ViewManagerModel;
import org.junit.jupiter.api.Test;
import use_case.switch_view.SwitchViewOutputData;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SwitchViewPresenterTest {

    @Test
    void switchesTheViewManagerToTheView() {
        final ViewManagerModel viewManagerModel = new ViewManagerModel();
        viewManagerModel.setState("log in");
        final List<String> switchedTo = new ArrayList<>();
        viewManagerModel.addListener(() -> switchedTo.add(viewManagerModel.getCurrentViewName()));

        new SwitchViewPresenter(viewManagerModel).prepareSuccessView(new SwitchViewOutputData("sign up"));

        assertEquals("sign up", viewManagerModel.getCurrentViewName());
        assertEquals(List.of("sign up"), switchedTo);
    }
}
