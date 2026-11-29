package splitter.client.model;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * tracks connectivity to the server and latest error message
 */
public class ConnectionModel {
    private boolean connected = true;
    private String errorMessage = null;
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    /**
     * constructs a new ConnectionModel initially marked as connected with no error message
     */
    public ConnectionModel() {}

    /**
     * registers a listener to be notified when the connection state changes
     *
     * @param listener the callback to invoke when connection state changes
     * @throws IllegalArgumentException if listener is null
     */
    public void addListener(Runnable listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener cannot be null");
        }
        listeners.add(listener);
    }

    /**
     * removes a registered listener so it will no longer receive connection updates
     *
     * @param listener the callback to remove
     * @throws IllegalArgumentException if listener is null
     */
    public void removeListener(Runnable listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener cannot be null");
        }
        listeners.remove(listener);
    }

    /**
     * notifies all registered listeners that connection state has changed
     */
    private void notifyListeners() {
        for (Runnable r : listeners) {
            try {
                r.run();
            } catch (Exception ignored) {}
        }
    }

    /**
     * marks the connection status as connected and clears any previous error message
     */
    public void markConnected() {
        boolean changed = !connected || errorMessage != null;
        this.connected = true;
        this.errorMessage = null;
        if (changed) {
            notifyListeners();
        }
    }

    /**
     * marks the connection status as disconnected with a specified failure message
     *
     * @param message the reason for disconnection, or default message if null
     */
    public void markDisconnected(String message) {
        boolean changed = connected || !Objects.equals(errorMessage, message);
        this.connected = false;
        this.errorMessage = message != null ? message : "Server unreachable";
        if (changed) {
            notifyListeners();
        }
    }

    /**
     * returns true if the client is currently connected to the server
     *
     * @return true if connected, false otherwise
     */
    public boolean isConnected() {
        return connected;
    }

    /**
     * returns the current connection error message, or null if connected
     *
     * @return the error message or null
     */
    public String getErrorMessage() {
        return errorMessage;
    }
}
