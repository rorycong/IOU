package splitter.client.controller;

import splitter.client.model.GroupListModel;
import splitter.client.model.GroupModel;
import splitter.client.model.SessionModel;
import splitter.client.view.ErrorMessageView;
import splitter.client.view.GroupView;
import splitter.client.view.HomeView;
import splitter.client.view.UsernameView;

import java.util.Objects;

/**
 * orchestrates application screen transitions between Create Username, Home, and Group screens
 */
public class AppController {
    private final SessionModel session;
    private final GroupModel group;
    private final GroupListModel groups;
    private final ErrorMessageView errors;

    private UsernameView usernameView;
    private HomeView homeView;
    private GroupView groupView;
    private SyncController sync;

    /**
     * constructs an AppController with required session, group, group list models, and error view
     *
     * @param session the session model
     * @param group the active group model
     * @param groups the list of user groups model
     * @param errors the error view for displaying error notifications
     * @throws IllegalArgumentException if any argument is null
     */
    public AppController(SessionModel session, GroupModel group, GroupListModel groups, ErrorMessageView errors) {
        if (session == null || group == null || groups == null || errors == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.session = session;
        this.group = group;
        this.groups = groups;
        this.errors = errors;
    }

    /**
     * connects view references and the synchronization controller to this application coordinator
     *
     * @param usernameView the username view
     * @param homeView the home view
     * @param groupView the group view
     * @param sync the sync controller
     */
    public void wire(UsernameView usernameView, HomeView homeView, GroupView groupView, SyncController sync) {
        this.usernameView = usernameView;
        this.homeView = homeView;
        this.groupView = groupView;
        this.sync = sync;
    }

    /**
     * initializes session state and displays the appropriate starting screen
     */
    public void start() {
        session.load();
        if (session.hasIdentity()) {
            showHomeScreen();
        } else {
            String notice = session.wasConfigUnreadable()
                    ? "Configuration was unreadable. Existing identity could not be recovered."
                    : null;
            showUsernameScreen(notice);
        }
    }

    /**
     * navigates to the Create Username screen and displays an optional notice message
     *
     * @param notice optional notice message to show on the username screen, or null
     */
    public void showUsernameScreen(String notice) {
        if (sync != null) sync.stop();
        if (homeView != null) homeView.hide();
        if (groupView != null) groupView.hide();
        if (usernameView != null) usernameView.show(notice);
    }

    /**
     * navigates to the Home screen and starts background polling for the user's groups
     */
    public void showHomeScreen() {
        if (group != null) group.clear();
        if (usernameView != null) usernameView.hide();
        if (groupView != null) groupView.hide();
        if (homeView != null) homeView.show();
        if (sync != null) sync.startHomePolling();
    }

    /**
     * navigates to the Group screen for the specified group and begins polling group data
     *
     * @param groupId the unique ID of the group to display
     */
    public void showGroupScreen(long groupId) {
        if (usernameView != null) usernameView.hide();
        if (homeView != null) homeView.hide();
        if (groupView != null) groupView.show();
        if (sync != null) sync.startGroupPolling(groupId);
    }

    /**
     * transitions back to the home screen when an open group is deleted, code changed, or user left
     *
     * @param message the explanation message to display in an error dialog
     */
    public void groupUnavailable(String message) {
        showHomeScreen();
        if (errors != null && message != null) {
            errors.show(message);
        }
    }
}
