package splitter.client.view;

import splitter.client.controller.HomeController;

import java.util.Objects;

/**
 * displays the modal dialog form for creating a new group
 */
public class CreateGroupView {
    private final HomeController controller;
    private boolean visible = false;

    /**
     * constructs a CreateGroupView wired to the home controller
     *
     * @param controller the HomeController handling group creation requests
     * @throws IllegalArgumentException if controller is null
     */
    public CreateGroupView(HomeController controller) {
        if (controller == null) {
            throw new IllegalArgumentException("controller cannot be null");
        }
        this.controller = controller;
    }

    /**
     * displays the create group modal dialog
     */
    public void show() {
        this.visible = true;
    }

    /**
     * hides and closes the create group modal dialog
     */
    public void hide() {
        this.visible = false;
    }

    /**
     * handles submission of the create group form by delegating to the home controller
     *
     * @param groupName the name entered for the new group
     * @param memberName the creator's member name
     */
    public void onSubmit(String groupName, String memberName) {
        hide();
        controller.createGroupRequested(groupName, memberName);
    }

    /**
     * returns true if the create group dialog is currently visible
     *
     * @return true if visible, false otherwise
     */
    public boolean isVisible() {
        return visible;
    }
}
