package splitter.client.controller;

import splitter.client.model.GroupModel;
import splitter.client.model.SessionModel;
import splitter.client.view.ConfirmDialogView;
import splitter.client.view.ErrorMessageView;
import splitter.shared.Result;

import java.util.Objects;

/**
 * handles group administrative operations including renaming, code generation, leaving, and cancelling all bills
 */
public class GroupAdminController {
    private final ServerConnection server;
    private final SessionModel session;
    private final GroupModel group;
    private final AppController app;
    private final SyncController sync;
    private final ConfirmDialogView confirm;
    private final ErrorMessageView errors;

    /**
     * constructs a GroupAdminController with required models, server connection, views, and sync controller
     *
     * @param server the server connection client
     * @param session the session model
     * @param group the active group model
     * @param app the application coordinator
     * @param sync the background synchronization controller
     * @param confirm the confirmation dialog view
     * @param errors the error message view
     * @throws IllegalArgumentException if any non-optional argument is null
     */
    public GroupAdminController(ServerConnection server, SessionModel session, GroupModel group,
                                AppController app, SyncController sync, ConfirmDialogView confirm,
                                ErrorMessageView errors) {
        if (server == null || session == null || group == null || app == null || confirm == null || errors == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.server = server;
        this.session = session;
        this.group = group;
        this.app = app;
        this.sync = sync;
        this.confirm = confirm;
        this.errors = errors;
    }

    /**
     * handles a request by the group owner to rename the active group
     *
     * @param newName the new group name submitted by the owner
     */
    public void renameGroupRequested(String newName) {
        long groupId = group.getGroupId();
        Result<Void> result = server.renameGroup(groupId, newName);
        if (result.isSuccess()) {
            if (sync != null) sync.refreshNow();
        } else {
            errors.show(result.getFailureReason());
        }
    }

    /**
     * handles a request by the group owner to generate a new 6-character group code
     */
    public void generateNewCodeRequested() {
        long groupId = group.getGroupId();
        Result<String> result = server.generateNewCode(groupId);
        if (result.isSuccess()) {
            session.saveGroupCode(groupId, result.getData());
            if (sync != null) sync.refreshNow();
        } else {
            errors.show(result.getFailureReason());
        }
    }

    /**
     * prompts the user for confirmation and submits a request to leave the active group
     */
    public void leaveGroupRequested() {
        long groupId = group.getGroupId();
        confirm.ask("Leave Group", "Are you sure you want to leave this group? This action cannot be undone.", () -> {
            Result<Void> result = server.leaveGroup(groupId);
            if (result.isSuccess()) {
                session.forgetGroupCode(groupId);
                app.showHomeScreen();
            } else {
                errors.show(result.getFailureReason());
            }
        });
    }

    /**
     * prompts the group owner for confirmation and submits a request to cancel all bills in the group
     */
    public void cancelAllBillsRequested() {
        long groupId = group.getGroupId();
        confirm.ask("Cancel All Bills", "Are you sure you want to cancel all bills? All bills will be permanently deleted.", () -> {
            Result<Void> result = server.cancelAllBills(groupId);
            if (result.isSuccess()) {
                if (sync != null) sync.refreshNow();
            } else {
                errors.show(result.getFailureReason());
            }
        });
    }

    /**
     * navigates the client application from the group screen back to the home screen
     */
    public void backToHomeRequested() {
        app.showHomeScreen();
    }
}
