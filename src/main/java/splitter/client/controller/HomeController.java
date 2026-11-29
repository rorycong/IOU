package splitter.client.controller;

import splitter.client.model.GroupListModel;
import splitter.client.model.GroupModel;
import splitter.client.model.SessionModel;
import splitter.client.view.ErrorMessageView;
import splitter.client.view.GroupCodePromptView;
import splitter.shared.FailureReasons;
import splitter.shared.GroupSnapshot;
import splitter.shared.InputValidator;
import splitter.shared.Result;

import java.util.Objects;
import java.util.Optional;

/**
 * handles user actions on the Home screen including creating, joining, and selecting groups
 */
public class HomeController {
    private final ServerConnection server;
    private final SessionModel session;
    private final GroupModel group;
    private final GroupListModel groups;
    private final AppController app;
    private final ErrorMessageView errors;
    private GroupCodePromptView promptView;

    /**
     * constructs a HomeController with required models, server connection, and views
     *
     * @param server the server connection client
     * @param session the session model managing saved codes
     * @param group the model for the active group
     * @param groups the list model of user's groups
     * @param app the application coordinator
     * @param errors the error view for displaying error dialogs
     * @throws IllegalArgumentException if any argument is null
     */
    public HomeController(ServerConnection server, SessionModel session, GroupModel group,
                          GroupListModel groups, AppController app, ErrorMessageView errors) {
        if (server == null || session == null || group == null || groups == null || app == null || errors == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.server = server;
        this.session = session;
        this.group = group;
        this.groups = groups;
        this.app = app;
        this.errors = errors;
    }

    /**
     * sets the view used to prompt the user for a group code when opening a group
     *
     * @param prompt the GroupCodePromptView instance
     */
    public void setGroupCodePromptView(GroupCodePromptView prompt) {
        this.promptView = prompt;
    }

    /**
     * handles a request to create a new group with the specified group and member names
     *
     * @param groupName the name for the new group
     * @param memberName the creator's display name within the group
     */
    public void createGroupRequested(String groupName, String memberName) {
        Result<GroupSnapshot> result = server.createGroup(groupName, memberName);
        if (result.isSuccess()) {
            GroupSnapshot snap = result.getData();
            group.replaceSnapshot(snap);
            if (snap.getGroupCode().isPresent()) {
                session.saveGroupCode(snap.getGroupId(), snap.getGroupCode().get());
            }
            app.showGroupScreen(snap.getGroupId());
        } else {
            errors.show(result.getFailureReason());
        }
    }

    /**
     * handles a request to join an existing group using its 6-character code
     *
     * @param groupCode the group invitation code
     * @param memberName the user's chosen display name in the group
     */
    public void joinGroupRequested(String groupCode, String memberName) {
        String normalizedCode = InputValidator.normalizeGroupCode(groupCode);
        Result<GroupSnapshot> result = server.joinGroup(normalizedCode, memberName);
        if (result.isSuccess()) {
            GroupSnapshot snap = result.getData();
            group.replaceSnapshot(snap);
            session.saveGroupCode(snap.getGroupId(), normalizedCode);
            app.showGroupScreen(snap.getGroupId());
        } else {
            errors.show(result.getFailureReason());
        }
    }

    /**
     * handles selection of a group from the home screen, opening it directly or prompting for code
     *
     * @param groupId the unique ID of the selected group
     * @param groupName the display name of the selected group
     */
    public void groupSelected(long groupId, String groupName) {
        Optional<String> savedCode = session.getSavedGroupCode(groupId);
        if (savedCode.isPresent()) {
            Result<GroupSnapshot> result = server.getGroup(groupId, savedCode.get());
            if (result.isSuccess()) {
                group.replaceSnapshot(result.getData());
                app.showGroupScreen(groupId);
            } else {
                if (FailureReasons.CODE_OUTDATED.equals(result.getFailureReason())) {
                    session.forgetGroupCode(groupId);
                    if (promptView != null) {
                        promptView.show(groupId, groupName);
                    } else {
                        errors.show("The group code has changed. Please enter the new code.");
                    }
                } else {
                    errors.show(result.getFailureReason());
                }
            }
        } else {
            if (promptView != null) {
                promptView.show(groupId, groupName);
            } else {
                errors.show("Please enter the group code.");
            }
        }
    }

    /**
     * processes an entered group code and opens the group if the code is valid
     *
     * @param groupId the ID of the group being accessed
     * @param groupCode the code entered by the user
     */
    public void groupCodeEntered(long groupId, String groupCode) {
        String normalized = InputValidator.normalizeGroupCode(groupCode);
        Result<GroupSnapshot> result = server.getGroup(groupId, normalized);
        if (result.isSuccess()) {
            session.saveGroupCode(groupId, normalized);
            group.replaceSnapshot(result.getData());
            app.showGroupScreen(groupId);
        } else {
            errors.show(result.getFailureReason());
        }
    }

    /**
     * updates the server address in the session model when modified by the user
     *
     * @param address the new server address URL
     */
    public void serverAddressChanged(String address) {
        if (address != null && !address.isBlank()) {
            session.setServerAddress(address.trim());
        }
    }
}
