package splitter.client.view;

/**
 * displays dismissible error messages and notifications to the user
 */
public class ErrorMessageView {
    private String lastMessage = null;
    private boolean visible = false;

    /**
     * constructs an ErrorMessageView initially hidden with no message
     */
    public ErrorMessageView() {}

    /**
     * displays an error or informational message to the user
     *
     * @param message the text message to display
     */
    public void show(String message) {
        this.lastMessage = message;
        this.visible = true;
    }

    /**
     * dismisses and clears the current error message dialog
     */
    public void dismiss() {
        this.visible = false;
        this.lastMessage = null;
    }

    /**
     * returns the most recently displayed error message text
     *
     * @return the last error message or null
     */
    public String getLastMessage() {
        return lastMessage;
    }

    /**
     * returns true if the error message view is currently visible
     *
     * @return true if visible, false otherwise
     */
    public boolean isVisible() {
        return visible;
    }
}
