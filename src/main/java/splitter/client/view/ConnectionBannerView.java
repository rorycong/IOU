package splitter.client.view;

import splitter.client.model.ConnectionModel;

import java.util.Objects;

/**
 * displays a top banner indicating when connection to the server is lost
 */
public class ConnectionBannerView {
    private final ConnectionModel connection;
    private boolean visible = false;
    private String message = null;

    /**
     * constructs a ConnectionBannerView observing the specified connection model
     *
     * @param connection the ConnectionModel to observe
     * @throws IllegalArgumentException if connection is null
     */
    public ConnectionBannerView(ConnectionModel connection) {
        if (connection == null) {
            throw new IllegalArgumentException("connection cannot be null");
        }
        this.connection = connection;
        this.connection.addListener(this::refresh);
        refresh();
    }

    /**
     * updates banner visibility and message according to current connection state
     */
    public void refresh() {
        if (!connection.isConnected()) {
            this.visible = true;
            this.message = connection.getErrorMessage();
        } else {
            this.visible = false;
            this.message = null;
        }
    }

    /**
     * returns true if the disconnection banner is currently visible
     *
     * @return true if visible, false otherwise
     */
    public boolean isVisible() {
        return visible;
    }

    /**
     * returns the current connection error message displayed on the banner
     *
     * @return the error message or null if connected
     */
    public String getMessage() {
        return message;
    }
}
