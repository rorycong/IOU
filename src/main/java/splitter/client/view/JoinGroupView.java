package splitter.client.view;

import splitter.client.controller.HomeController;
import splitter.client.model.ConnectionModel;

import java.util.Objects;

/**
 * displays the modal dialog form for joining an existing group with an invitation code
 */
public class JoinGroupView {
    private final HomeController controller;
    private final ConnectionModel connection;
    private boolean visible = false;

    /**
     * constructs a JoinGroupView wired to the home controller and connection model
     *
     * @param controller the HomeController handling join requests
     * @param connection the ConnectionModel tracking network connectivity
     * @throws IllegalArgumentException if controller or connection is null
     */
    public JoinGroupView(HomeController controller, ConnectionModel connection) {
        if (controller == null || connection == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.controller = controller;
        this.connection = connection;
    }

    /**
     * displays the join group modal dialog
     */
    public void show() {
        this.visible = true;
    }

    /**
     * hides and closes the join group modal dialog
     */
    public void hide() {
        this.visible = false;
    }

    /**
     * returns true if the submit button should be enabled based on input validity and connectivity
     *
     * @param groupCode the group code entered
     * @param memberName the member display name entered
     * @return true if join inputs are valid and client is connected, false otherwise
     */
    public boolean isSubmitEnabled(String groupCode, String memberName) {
        if (!connection.isConnected()) {
            return false;
        }
        return groupCode != null && !groupCode.trim().isEmpty() &&
                memberName != null && !memberName.trim().isEmpty();
    }

    /**
     * handles submission of the join group form by delegating to the home controller
     *
     * @param groupCode the entered group invitation code
     * @param memberName the user's chosen display name
     */
    public void onSubmit(String groupCode, String memberName) {
        if (isSubmitEnabled(groupCode, memberName)) {
            hide();
            controller.joinGroupRequested(groupCode, memberName);
        }
    }

    /**
     * returns true if the join group dialog is currently visible
     *
     * @return true if visible, false otherwise
     */
    public boolean isVisible() {
        return visible;
    }
}
