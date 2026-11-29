package splitter.client.view;

import splitter.client.controller.HomeController;
import splitter.client.model.ConnectionModel;
import splitter.client.model.GroupListModel;
import splitter.client.model.SessionModel;
import splitter.shared.GroupSummary;

import java.util.List;
import java.util.Objects;

/**
 * displays the main Home screen listing the user's groups with controls to create or join groups
 */
public class HomeView {
    private final HomeController controller;
    private final GroupListModel groups;
    private final SessionModel session;
    private final ConnectionModel connection;
    private final CreateGroupView createGroup;
    private final JoinGroupView joinGroup;

    private boolean visible = false;

    /**
     * constructs a HomeView wired to required controllers, models, and child dialog views
     *
     * @param controller the HomeController
     * @param groups the GroupListModel holding the list of groups
     * @param session the SessionModel storing username and server address
     * @param connection the ConnectionModel tracking connection status
     * @param createGroup the CreateGroupView dialog
     * @param joinGroup the JoinGroupView dialog
     * @throws IllegalArgumentException if any argument is null
     */
    public HomeView(HomeController controller, GroupListModel groups, SessionModel session,
                    ConnectionModel connection, CreateGroupView createGroup, JoinGroupView joinGroup) {
        if (controller == null || groups == null || session == null || connection == null ||
                createGroup == null || joinGroup == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.controller = controller;
        this.groups = groups;
        this.session = session;
        this.connection = connection;
        this.createGroup = createGroup;
        this.joinGroup = joinGroup;

        this.groups.addListener(this::refresh);
        this.connection.addListener(this::refresh);
    }

    /**
     * displays the Home screen and updates its rendered group rows
     */
    public void show() {
        this.visible = true;
        refresh();
    }

    /**
     * hides the Home screen
     */
    public void hide() {
        this.visible = false;
    }

    /**
     * refreshes the displayed group list rows and connection status indicators
     */
    public void refresh() {
        // Redraw/update data
    }

    /**
     * handles selection of a group from the list by delegating to the home controller
     *
     * @param groupId the unique group identifier
     * @param groupName the name of the selected group
     */
    public void onGroupSelected(long groupId, String groupName) {
        controller.groupSelected(groupId, groupName);
    }

    /**
     * opens the Create Group dialog view
     */
    public void onCreateGroupClicked() {
        createGroup.show();
    }

    /**
     * opens the Join Group dialog view
     */
    public void onJoinGroupClicked() {
        joinGroup.show();
    }

    /**
     * updates the server address in response to user editing
     *
     * @param address the edited server URL
     */
    public void onServerAddressEdited(String address) {
        controller.serverAddressChanged(address);
    }

    /**
     * returns true if the Home view is currently visible
     *
     * @return true if visible, false otherwise
     */
    public boolean isVisible() {
        return visible;
    }

    /**
     * returns the current user's username displayed on the home screen
     *
     * @return the username
     */
    public String getUsername() {
        return session.getUsername();
    }

    /**
     * returns the current server address displayed on the home screen
     *
     * @return the server address URL
     */
    public String getServerAddress() {
        return session.getServerAddress();
    }

    /**
     * returns the list of groups currently shown on the home screen
     *
     * @return unmodifiable list of group summaries
     */
    public List<GroupSummary> getGroupList() {
        return groups.getGroups();
    }

    /**
     * returns true if the user is a current member of at least one group
     *
     * @return true if group list is non-empty, false otherwise
     */
    public boolean hasGroups() {
        return !groups.getGroups().isEmpty();
    }

    /**
     * returns true if the client is currently connected to the server
     *
     * @return true if connected, false otherwise
     */
    public boolean isConnected() {
        return connection.isConnected();
    }
}
