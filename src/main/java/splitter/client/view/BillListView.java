package splitter.client.view;

import splitter.client.controller.BillActionController;
import splitter.client.model.GroupModel;
import splitter.shared.Bill;
import splitter.shared.Formatting;
import splitter.shared.InputValidator;
import splitter.shared.Member;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * displays the scrollable list of recorded bills in the active group ordered newest to oldest
 */
public class BillListView {
    private final BillActionController controller;
    private final GroupModel group;

    /**
     * represents a rendered bill row in the Bills area
     */
    public static class BillRow {
        public final long id;
        public final String description;
        public final String totalFormatted;
        public final String ownerDisplay;
        public final String dateFormatted;
        public final String paidStatus;
        public final boolean isSelected;

        /**
         * constructs a BillRow with all rendered bill attributes
         *
         * @param id the unique bill ID
         * @param description the bill description
         * @param totalFormatted the formatted total dollar amount
         * @param ownerDisplay the bill owner name with "(left)" suffix if former member
         * @param dateFormatted formatted suggested date or "No date"
         * @param paidStatus ratio string of confirmed shares (e.g. "2 of 3 paid")
         * @param isSelected true if this bill is currently selected
         */
        public BillRow(long id, String description, String totalFormatted, String ownerDisplay,
                       String dateFormatted, String paidStatus, boolean isSelected) {
            this.id = id;
            this.description = description;
            this.totalFormatted = totalFormatted;
            this.ownerDisplay = ownerDisplay;
            this.dateFormatted = dateFormatted;
            this.paidStatus = paidStatus;
            this.isSelected = isSelected;
        }
    }

    private final List<BillRow> rows = new ArrayList<>();

    /**
     * constructs a BillListView observing the group model and wired to the bill action controller
     *
     * @param controller the BillActionController
     * @param group the GroupModel to observe
     * @throws IllegalArgumentException if controller or group is null
     */
    public BillListView(BillActionController controller, GroupModel group) {
        if (controller == null || group == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.controller = controller;
        this.group = group;
        this.group.addListener(this::refresh);
        refresh();
    }

    /**
     * recalculates and refreshes the list of bill rows from the active group snapshot
     */
    public void refresh() {
        rows.clear();
        Optional<Long> selectedId = group.getSelectedBillId();
        List<Bill> bills = group.getSnapshot().map(s -> s.getBills()).orElse(Collections.emptyList());
        List<Member> allMembers = group.getSnapshot().map(s -> s.getMembers()).orElse(Collections.emptyList());

        for (Bill b : bills) {
            String ownerName = b.getBillOwnerMemberName();
            boolean ownerHasLeft = false;
            for (Member m : allMembers) {
                if (InputValidator.namesEqual(m.getName(), ownerName)) {
                    ownerHasLeft = m.hasLeft();
                    break;
                }
            }
            String ownerDisplay = ownerHasLeft ? ownerName + " (left)" : ownerName;
            String dateFormatted = Formatting.formatDateOrNone(b.getSuggestedDateValue());
            String paidStatus = b.getPaidSharesCount() + " of " + b.getPayableSharesCount() + " paid";
            boolean isSel = selectedId.isPresent() && selectedId.get() == b.getId();

            rows.add(new BillRow(
                    b.getId(),
                    b.getDescription(),
                    Formatting.formatCents(b.getTotalCents()),
                    ownerDisplay,
                    dateFormatted,
                    paidStatus,
                    isSel
            ));
        }
    }

    /**
     * handles selection of a bill row by delegating to the controller
     *
     * @param billId the ID of the selected bill
     */
    public void onBillSelected(long billId) {
        controller.billSelected(billId);
    }

    /**
     * returns an unmodifiable list of rendered bill rows
     *
     * @return unmodifiable list of BillRow objects
     */
    public List<BillRow> getRows() {
        return Collections.unmodifiableList(rows);
    }

    /**
     * returns true if the active group has at least one recorded bill
     *
     * @return true if bills exist, false otherwise
     */
    public boolean hasBills() {
        return !rows.isEmpty();
    }
}
