package splitter.client.view;

import splitter.client.controller.GroupAdminController;
import splitter.client.model.ConnectionModel;
import splitter.client.model.GroupModel;
import splitter.shared.GroupSnapshot;

import java.util.Objects;
import java.util.Optional;

/**
 * represents the top-level group screen view containing header controls, member list, bill list,
 * bill details, create bill form, and connection banner
 */
public class GroupView {
    private final GroupAdminController controller;
    private final GroupModel group;
    private final ConnectionModel connection;
    private final MemberListView members;
    private final BillListView bills;
    private final BillDetailsView details;
    private final CreateBillView createBill;
    private final ConnectionBannerView banner;

    private boolean visible = false;
    private boolean codeVisible = false;

    /**
     * constructs a group view composed of child views and controllers
     *
     * @param controller the group admin controller handling admin actions
     * @param group the group model maintaining the active group state
     * @param connection the connection model tracking network status
     * @param members the member list subview
     * @param bills the bill list subview
     * @param details the bill details subview
     * @param createBill the create bill form subview
     * @param banner the connection banner subview
     * @throws NullPointerException if any argument is null
     */
    public GroupView(GroupAdminController controller, GroupModel group, ConnectionModel connection,
                     MemberListView members, BillListView bills, BillDetailsView details,
                     CreateBillView createBill, ConnectionBannerView banner) {
        this.controller = Objects.requireNonNull(controller, "GroupAdminController cannot be null");
        this.group = Objects.requireNonNull(group, "GroupModel cannot be null");
        this.connection = Objects.requireNonNull(connection, "ConnectionModel cannot be null");
        this.members = Objects.requireNonNull(members, "MemberListView cannot be null");
        this.bills = Objects.requireNonNull(bills, "BillListView cannot be null");
        this.details = Objects.requireNonNull(details, "BillDetailsView cannot be null");
        this.createBill = Objects.requireNonNull(createBill, "CreateBillView cannot be null");
        this.banner = Objects.requireNonNull(banner, "ConnectionBannerView cannot be null");

        this.group.addListener(this::refresh);
        this.connection.addListener(this::refresh);
    }

    /**
     * makes the group view visible and refreshes child view components
     */
    public void show() {
        this.visible = true;
        this.codeVisible = false;
        refresh();
    }

    /**
     * hides the group view and resets code visibility
     */
    public void hide() {
        this.visible = false;
        this.codeVisible = false;
    }

    /**
     * redraws and synchronizes child views upon model changes
     */
    public void refresh() {
        // Redraw child views if needed
    }

    /**
     * handles the back button click and notifies the controller to navigate back to the home screen
     */
    public void onBackClicked() {
        controller.backToHomeRequested();
    }

    /**
     * handles the leave group button click and notifies the controller
     */
    public void onLeaveClicked() {
        controller.leaveGroupRequested();
    }

    /**
     * handles the submission of a new group name if owner controls are enabled
     *
     * @param newName the new group name to set
     */
    public void onRenameSubmitted(String newName) {
        if (isOwnerControlsEnabled()) {
            controller.renameGroupRequested(newName);
        }
    }

    /**
     * toggles the visibility of the group invitation code if owner controls are enabled
     */
    public void onShowCodeToggled() {
        if (isOwnerControlsEnabled()) {
            this.codeVisible = !this.codeVisible;
        }
    }

    /**
     * handles the generate new group code action if owner controls are enabled
     */
    public void onGenerateCodeClicked() {
        if (isOwnerControlsEnabled()) {
            controller.generateNewCodeRequested();
        }
    }

    /**
     * handles the cancel all bills action if owner controls are enabled
     */
    public void onCancelAllClicked() {
        if (isOwnerControlsEnabled()) {
            controller.cancelAllBillsRequested();
        }
    }

    /**
     * returns whether this view is currently visible
     *
     * @return true if visible, false otherwise
     */
    public boolean isVisible() {
        return visible;
    }

    /**
     * returns the display name of the current group
     *
     * @return the group name string, or an empty string if not loaded
     */
    public String getGroupName() {
        return group.getSnapshot().map(GroupSnapshot::getGroupName).orElse("");
    }

    /**
     * returns whether the current user is the owner of this group
     *
     * @return true if the current user is the owner, false otherwise
     */
    public boolean isOwner() {
        return group.currentUserIsGroupOwner();
    }

    /**
     * returns whether owner controls are currently enabled
     *
     * @return true if the user is the owner and connected to the server, false otherwise
     */
    public boolean isOwnerControlsEnabled() {
        return isOwner() && connection.isConnected();
    }

    /**
     * returns whether the group code is currently revealed to the user
     *
     * @return true if the code is revealed, false otherwise
     */
    public boolean isCodeVisible() {
        return codeVisible;
    }

    /**
     * returns the group code if it is set to visible and the user is the owner
     *
     * @return an optional containing the group code string if visible and authorized, or empty otherwise
     */
    public Optional<String> getDisplayedCode() {
        if (codeVisible && isOwner()) {
            return group.getSnapshot().flatMap(GroupSnapshot::getGroupCode);
        }
        return Optional.empty();
    }

    /**
     * returns the member list subview
     *
     * @return the member list view
     */
    public MemberListView getMembers() {
        return members;
    }

    /**
     * returns the bill list subview
     *
     * @return the bill list view
     */
    public BillListView getBills() {
        return bills;
    }

    /**
     * returns the bill details subview
     *
     * @return the bill details view
     */
    public BillDetailsView getDetails() {
        return details;
    }

    /**
     * returns the create bill form subview
     *
     * @return the create bill view
     */
    public CreateBillView getCreateBill() {
        return createBill;
    }

    /**
     * returns the connection banner subview
     *
     * @return the connection banner view
     */
    public ConnectionBannerView getBanner() {
        return banner;
    }
}
