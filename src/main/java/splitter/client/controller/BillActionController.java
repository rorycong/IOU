package splitter.client.controller;

import splitter.client.model.BillFormModel;
import splitter.client.model.GroupModel;
import splitter.client.view.ConfirmDialogView;
import splitter.client.view.ErrorMessageView;
import splitter.shared.FailureReasons;
import splitter.shared.InputValidator;
import splitter.shared.NewBill;
import splitter.shared.Result;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * handles user actions for bill creation, date modifications, payment confirmations, and bill cancellations
 */
public class BillActionController {
    private final ServerConnection server;
    private final GroupModel group;
    private final BillFormModel form;
    private final SyncController sync;
    private final ConfirmDialogView confirm;
    private final ErrorMessageView errors;

    /**
     * constructs a BillActionController with required models, server connection, views, and sync controller
     *
     * @param server the server connection client
     * @param group the active group model
     * @param form the bill creation form model
     * @param sync the background synchronization controller
     * @param confirm the confirmation dialog view
     * @param errors the error message view
     * @throws IllegalArgumentException if any non-optional argument is null
     */
    public BillActionController(ServerConnection server, GroupModel group, BillFormModel form,
                                SyncController sync, ConfirmDialogView confirm, ErrorMessageView errors) {
        if (server == null || group == null || form == null || confirm == null || errors == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.server = server;
        this.group = group;
        this.form = form;
        this.sync = sync;
        this.confirm = confirm;
        this.errors = errors;
    }

    /**
     * updates the bill description text in the bill form model
     *
     * @param text the description entered by the user
     */
    public void descriptionChanged(String text) {
        form.setDescription(text);
    }

    /**
     * updates the total dollar amount text in the bill form model
     *
     * @param text the amount entered by the user
     */
    public void amountChanged(String text) {
        form.setAmountText(text);
    }

    /**
     * updates the weight text for a specified member in the bill form model
     *
     * @param memberName the name of the member
     * @param text the weight value entered
     */
    public void weightChanged(String memberName, String text) {
        form.setWeightText(memberName, text);
    }

    /**
     * updates the suggested payback date text in the bill form model
     *
     * @param text the date string in yyyy-mm-dd format
     */
    public void dateChanged(String text) {
        form.setDateText(text);
    }

    /**
     * splits weights equally among all current members in the active group
     */
    public void splitEquallyRequested() {
        form.applyEqualSplit();
    }

    /**
     * validates form inputs and submits a request to record a new bill on the server
     */
    public void createBillRequested() {
        Optional<NewBill> optBill = form.buildNewBill();
        if (optBill.isEmpty()) {
            errors.show("Please ensure all fields are valid and weights sum to 1.00");
            return;
        }

        long groupId = group.getGroupId();
        Result<Long> result = server.createBill(groupId, optBill.get());
        if (result.isSuccess()) {
            form.clear();
            if (sync != null) sync.refreshNow();
        } else {
            errors.show(result.getFailureReason());
        }
    }

    /**
     * selects a bill by ID to display its detailed breakdown in the Bills area
     *
     * @param billId the ID of the selected bill
     */
    public void billSelected(long billId) {
        group.selectBill(billId);
    }

    /**
     * handles a request by the bill owner to change or clear the suggested payback date
     *
     * @param billId the ID of the bill being updated
     * @param newDateText the new date text in yyyy-mm-dd format or empty to clear
     */
    public void changeDateRequested(long billId, String newDateText) {
        Result<LocalDate> dateRes = InputValidator.parseOptionalDate(newDateText);
        if (!dateRes.isSuccess()) {
            errors.show(dateRes.getFailureReason());
            return;
        }

        long groupId = group.getGroupId();
        Result<Void> result = server.changeSuggestedDate(groupId, billId, dateRes.getData());
        if (result.isSuccess()) {
            if (sync != null) sync.refreshNow();
        } else {
            if (FailureReasons.BILL_NOT_FOUND.equals(result.getFailureReason())) {
                errors.show("The bill was already cancelled.");
            } else {
                errors.show(result.getFailureReason());
            }
        }
    }

    /**
     * handles a request to confirm payment of a member's share for the specified bill
     *
     * @param billId the ID of the bill
     * @param memberName the name of the member whose payment was received
     */
    public void confirmPaymentRequested(long billId, String memberName) {
        long groupId = group.getGroupId();
        Result<Void> result = server.confirmPayment(groupId, billId, memberName);
        if (result.isSuccess()) {
            if (sync != null) sync.refreshNow();
        } else {
            if (FailureReasons.BILL_NOT_FOUND.equals(result.getFailureReason())) {
                errors.show("The bill was already cancelled.");
            } else {
                errors.show(result.getFailureReason());
            }
        }
    }

    /**
     * prompts the user for confirmation and submits a request to cancel the specified bill
     *
     * @param billId the ID of the bill to cancel
     */
    public void cancelBillRequested(long billId) {
        long groupId = group.getGroupId();
        confirm.ask("Cancel Bill", "Are you sure you want to cancel this bill? This action cannot be undone.", () -> {
            Result<Void> result = server.cancelBill(groupId, billId);
            if (result.isSuccess()) {
                if (sync != null) sync.refreshNow();
            } else {
                if (FailureReasons.BILL_NOT_FOUND.equals(result.getFailureReason())) {
                    errors.show("The bill was already cancelled.");
                } else {
                    errors.show(result.getFailureReason());
                }
            }
        });
    }
}
