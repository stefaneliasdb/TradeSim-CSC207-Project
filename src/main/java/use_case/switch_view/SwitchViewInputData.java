package use_case.switch_view;

/**
 * The Input Data for the Switch View Use Case.
 */
public class SwitchViewInputData {

    private final String viewName;

    public SwitchViewInputData(String viewName) {
        this.viewName = viewName;
    }

    String getViewName() {
        return viewName;
    }
}
