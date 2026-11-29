package splitter.client.view;

import splitter.client.controller.HomeController;

import java.util.Objects;

/**
 * displays a modal prompt asking the user for a group code when selecting a group with no saved code
 */
public class GroupCodePromptView {
    private final HomeController controller;
    private boolean visible = false;
    private long currentGroupId = 0;
    private String currentGroupName = "";

    /**
     * constructs a GroupCodePromptView wired to the home controller
     *
     * @param controller the HomeController handling code verification
     * @throws IllegalArgumentException if controller is null
     */
    public GroupCodePromptView(HomeController controller) {
        if (controller == null) {
            throw new IllegalArgumentException("controller cannot be null");
        }
        this.controller = controller;
    }

    /**
     * displays the code prompt modal dialog for the specified group
     *
     * @param groupId the unique ID of the group
     * @param groupName the name of the group
     */
    public void show(long groupId, String groupName) {
        this.currentGroupId = groupId;
        this.currentGroupName = groupName != null ? groupName : "";
        this.visible = true;
    }

    /**
     * hides and resets the group code prompt dialog
     */
    public void hide() {
        this.visible = false;
        this.currentGroupId = 0;
        this.currentGroupName = "";
    }

    /**
     * handles submission of the entered group code by delegating to the home controller
     *
     * @param groupId the ID of the group
     * @param groupCode the group code entered by the user
     */
    public void onSubmit(long groupId, String groupCode) {
        hide();
        controller.groupCodeEntered(groupId, groupCode);
    }

    /**
     * returns true if the prompt dialog is currently visible
     *
     * @return true if visible, false otherwise
     */
    public boolean isVisible() {
        return visible;
    }

    /**
     * returns the ID of the group currently prompted for
     *
     * @return the group ID
     */
    public long getCurrentGroupId() {
        return currentGroupId;
    }

    /**
     * returns the display name of the group currently prompted for
     *
     * @return the group name
     */
    public String getCurrentGroupName() {
        return currentGroupName;
    }
}
