package use_case.switch_view;

/**
 * Output Data for the Switch View Use Case.
 */
public class SwitchViewOutputData {

    private final String viewName;

    public SwitchViewOutputData(String viewName) {
        this.viewName = viewName;
    }

    public String getViewName() {
        return viewName;
    }
}
