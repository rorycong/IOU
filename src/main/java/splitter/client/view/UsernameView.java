package splitter.client.view;

import splitter.client.controller.UsernameController;
import splitter.client.model.ConnectionModel;
import splitter.client.model.SessionModel;
import splitter.shared.InputValidator;

import java.util.Objects;

/**
 * displays the Create Username screen with server address and username input controls
 */
public class UsernameView {
    private final UsernameController controller;
    private final SessionModel session;
    private final ConnectionModel connection;

    private boolean visible = false;
    private String notice = null;

    /**
     * constructs a UsernameView bound to the controller, session model, and connection model
     *
     * @param controller the UsernameController handling user creation
     * @param session the session model containing saved server address
     * @param connection the connection model tracking network availability
     * @throws IllegalArgumentException if any argument is null
     */
    public UsernameView(UsernameController controller, SessionModel session, ConnectionModel connection) {
        if (controller == null || session == null || connection == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.controller = controller;
        this.session = session;
        this.connection = connection;
    }

    /**
     * displays the username creation screen with an optional notice message
     *
     * @param notice optional notice to display, or null
     */
    public void show(String notice) {
        this.visible = true;
        this.notice = notice;
    }

    /**
     * hides the username creation screen
     */
    public void hide() {
        this.visible = false;
        this.notice = null;
    }

    /**
     * returns true if the Create button should be enabled based on username validity and connection
     *
     * @param username the username string entered by the user
     * @return true if valid and connected, false otherwise
     */
    public boolean isCreateEnabled(String username) {
        if (!connection.isConnected()) {
            return false;
        }
        return InputValidator.validateUsername(username).isSuccess();
    }

    /**
     * handles click of the Create button by delegating user registration to the controller
     *
     * @param username the entered username
     * @param serverAddress the entered server address
     */
    public void onCreateClicked(String username, String serverAddress) {
        if (isCreateEnabled(username)) {
            controller.createUsernameRequested(username, serverAddress);
        }
    }

    /**
     * returns true if the username view is currently visible
     *
     * @return true if visible, false otherwise
     */
    public boolean isVisible() {
        return visible;
    }

    /**
     * returns the optional notice message currently displayed
     *
     * @return the notice message or null
     */
    public String getNotice() {
        return notice;
    }

    /**
     * returns the default server address stored in the local session configuration
     *
     * @return the server address string
     */
    public String getSavedServerAddress() {
        return session.getServerAddress();
    }
}
