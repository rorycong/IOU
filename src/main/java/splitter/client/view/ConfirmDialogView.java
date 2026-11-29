package splitter.client.view;

import java.util.Objects;

/**
 * displays confirmation dialogs for destructive actions such as leaving a group or cancelling bills
 */
public class ConfirmDialogView {
    private String lastTitle;
    private String lastMessage;
    private Runnable pendingConfirm;
    private boolean autoConfirmForTest = false;

    /**
     * constructs a ConfirmDialogView with no active confirmation request
     */
    public ConfirmDialogView() {}

    /**
     * enables or disables automatic confirmation for automated unit testing
     *
     * @param autoConfirm true to auto-execute confirmation callbacks immediately
     */
    public void setAutoConfirmForTest(boolean autoConfirm) {
        this.autoConfirmForTest = autoConfirm;
    }

    /**
     * prompts the user with a title and message, executing the callback if confirmed
     *
     * @param title the dialog title
     * @param message the detailed confirmation warning message
     * @param onConfirm the callback to run if the user confirms
     */
    public void ask(String title, String message, Runnable onConfirm) {
        this.lastTitle = title;
        this.lastMessage = message;
        this.pendingConfirm = onConfirm;

        if (autoConfirmForTest && onConfirm != null) {
            onConfirm.run();
            this.pendingConfirm = null;
        }
    }

    /**
     * simulates the user selecting the confirm option and executes the pending action
     */
    public void userConfirms() {
        if (pendingConfirm != null) {
            Runnable r = pendingConfirm;
            pendingConfirm = null;
            r.run();
        }
    }

    /**
     * simulates the user selecting the cancel option and discards the pending action
     */
    public void userCancels() {
        pendingConfirm = null;
    }

    /**
     * returns the title of the last displayed confirmation dialog
     *
     * @return the dialog title
     */
    public String getLastTitle() {
        return lastTitle;
    }

    /**
     * returns the message of the last displayed confirmation dialog
     *
     * @return the confirmation message
     */
    public String getLastMessage() {
        return lastMessage;
    }

    /**
     * returns true if a confirmation dialog is currently awaiting user action
     *
     * @return true if waiting for user confirmation, false otherwise
     */
    public boolean isAsking() {
        return pendingConfirm != null;
    }
}
