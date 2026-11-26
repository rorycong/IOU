package splitter.client.view;

import splitter.client.controller.BillActionController;
import splitter.client.model.ConnectionModel;
import splitter.client.model.GroupModel;
import splitter.shared.Bill;
import splitter.shared.BillShare;
import splitter.shared.Formatting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * displays detailed share breakdowns and action buttons for the selected bill
 */
public class BillDetailsView {
    private final BillActionController controller;
    private final GroupModel group;
    private final ConnectionModel connection;

    /**
     * represents a rendered member share row in the bill details table
     */
    public static class ShareRow {
        public final String memberName;
        public final String weightFormatted;
        public final String shareFormatted;
        public final boolean isPaid;
        public final boolean canConfirm;

        /**
         * constructs a ShareRow with rendered member share information
         *
         * @param memberName the member's display name
         * @param weightFormatted the formatted weight percentage string
         * @param shareFormatted the formatted share dollar amount
         * @param isPaid true if this share is confirmed paid
         * @param canConfirm true if the confirm payment button should be enabled
         */
        public ShareRow(String memberName, String weightFormatted, String shareFormatted, boolean isPaid, boolean canConfirm) {
            this.memberName = memberName;
            this.weightFormatted = weightFormatted;
            this.shareFormatted = shareFormatted;
            this.isPaid = isPaid;
            this.canConfirm = canConfirm;
        }
    }

    private Long billId = null;
    private String description = "";
    private String totalFormatted = "";
    private String statusText = "";
    private boolean canChangeDate = false;
    private boolean canCancelBill = false;
    private final List<ShareRow> shareRows = new ArrayList<>();

    /**
     * constructs a BillDetailsView observing group selection and connectivity
     *
     * @param controller the BillActionController
     * @param group the GroupModel holding bill data
     * @param connection the ConnectionModel tracking connection state
     * @throws IllegalArgumentException if any argument is null
     */
    public BillDetailsView(BillActionController controller, GroupModel group, ConnectionModel connection) {
        if (controller == null || group == null || connection == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.controller = controller;
        this.group = group;
        this.connection = connection;

        this.group.addListener(this::refresh);
        this.connection.addListener(this::refresh);
        refresh();
    }

    /**
     * updates rendered details, buttons, and member shares for the currently selected bill
     */
    public void refresh() {
        shareRows.clear();
        Optional<Long> optSelected = group.getSelectedBillId();
        if (optSelected.isEmpty()) {
            billId = null;
            description = "";
            totalFormatted = "";
            statusText = "";
            canChangeDate = false;
            canCancelBill = false;
            return;
        }

        long bid = optSelected.get();
        Optional<Bill> optBill = group.findBill(bid);
        if (optBill.isEmpty()) {
            billId = null;
            return;
        }

        Bill bill = optBill.get();
        this.billId = bill.getId();
        this.description = bill.getDescription();
        this.totalFormatted = Formatting.formatCents(bill.getTotalCents());
        this.statusText = bill.isFullyPaid() ? "Settled" : "Open";

        boolean connected = connection.isConnected();
        this.canChangeDate = connected && group.canChangeDate(bid);
        this.canCancelBill = connected && group.canCancelBill(bid);
        boolean canConfirmAny = connected && group.canConfirmPayments(bid);

        for (BillShare s : bill.getShares()) {
            if (s.getShareCents() == 0 && s.getWeightHundredths() == 0) {
                continue;
            }
            boolean isPaid = s.isConfirmed();
            boolean canConfirmThis = canConfirmAny && !isPaid;
            shareRows.add(new ShareRow(
                    s.getMemberName(),
                    Formatting.formatWeight(s.getWeightHundredths()),
                    Formatting.formatCents(s.getShareCents()),
                    isPaid,
                    canConfirmThis
            ));
        }
    }

    /**
     * handles click of the Confirm Payment button for a member's share
     *
     * @param billId the bill ID
     * @param memberName the name of the paying member
     */
    public void onConfirmPaymentClicked(long billId, String memberName) {
        controller.confirmPaymentRequested(billId, memberName);
    }

    /**
     * handles submission of a modified suggested date
     *
     * @param billId the bill ID
     * @param newDateText the new date text in yyyy-mm-dd format or empty
     */
    public void onChangeDateSubmitted(long billId, String newDateText) {
        controller.changeDateRequested(billId, newDateText);
    }

    /**
     * handles click of the Cancel Bill button
     *
     * @param billId the ID of the bill to cancel
     */
    public void onCancelBillClicked(long billId) {
        controller.cancelBillRequested(billId);
    }

    /**
     * returns true if a bill is currently selected and displaying details
     *
     * @return true if a bill is selected, false otherwise
     */
    public boolean hasSelection() {
        return billId != null;
    }

    /**
     * returns the ID of the currently selected bill, or null if none selected
     *
     * @return the bill ID or null
     */
    public Long getBillId() {
        return billId;
    }

    /**
     * returns the description of the selected bill
     *
     * @return the description string
     */
    public String getDescription() {
        return description;
    }

    /**
     * returns the formatted total dollar amount of the selected bill
     *
     * @return the total amount string
     */
    public String getTotalFormatted() {
        return totalFormatted;
    }

    /**
     * returns the settlement status text ("Settled" or "Open")
     *
     * @return the status string
     */
    public String getStatusText() {
        return statusText;
    }

    /**
     * returns true if the current user is permitted to change the suggested payback date
     *
     * @return true if date control is enabled, false otherwise
     */
    public boolean isCanChangeDate() {
        return canChangeDate;
    }

    /**
     * returns true if the current user is permitted to cancel the selected bill
     *
     * @return true if cancel control is enabled, false otherwise
     */
    public boolean isCanCancelBill() {
        return canCancelBill;
    }

    /**
     * returns an unmodifiable list of rendered share breakdown rows
     *
     * @return unmodifiable list of ShareRow objects
     */
    public List<ShareRow> getShareRows() {
        return Collections.unmodifiableList(shareRows);
    }
}
