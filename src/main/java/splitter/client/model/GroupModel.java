package splitter.client.model;

import splitter.shared.Bill;
import splitter.shared.GroupSnapshot;
import splitter.shared.InputValidator;
import splitter.shared.Member;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * stores the active group's snapshot and tracks bill selection and permission checks
 */
public class GroupModel {
    private GroupSnapshot snapshot;
    private Long selectedBillId = null;
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    /**
     * constructs a new GroupModel with no active group or selection
     */
    public GroupModel() {}

    /**
     * registers a listener to be notified when group data or bill selection changes
     *
     * @param listener the callback to invoke upon changes
     * @throws IllegalArgumentException if listener is null
     */
    public void addListener(Runnable listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener cannot be null");
        }
        listeners.add(listener);
    }

    /**
     * removes a registered listener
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
     * notifies all registered listeners that the group state has changed
     */
    private void notifyListeners() {
        for (Runnable r : listeners) {
            try {
                r.run();
            } catch (Exception ignored) {}
        }
    }

    /**
     * replaces the current group snapshot with an updated snapshot and validates selection
     *
     * @param newSnapshot the updated group snapshot or null to clear
     */
    public synchronized void replaceSnapshot(GroupSnapshot newSnapshot) {
        if (!Objects.equals(this.snapshot, newSnapshot)) {
            this.snapshot = newSnapshot;
            if (newSnapshot != null && selectedBillId != null) {
                if (newSnapshot.findBill(selectedBillId).isEmpty()) {
                    selectedBillId = null;
                }
            }
            notifyListeners();
        }
    }

    /**
     * clears the active group snapshot and resets selection
     */
    public synchronized void clear() {
        this.snapshot = null;
        this.selectedBillId = null;
        notifyListeners();
    }

    /**
     * returns an Optional containing the active group snapshot, if present
     *
     * @return Optional containing the active snapshot
     */
    public synchronized Optional<GroupSnapshot> getSnapshot() {
        return Optional.ofNullable(snapshot);
    }

    /**
     * returns the unique identifier of the active group, or 0 if no group is open
     *
     * @return the group ID
     */
    public synchronized long getGroupId() {
        return snapshot != null ? snapshot.getGroupId() : 0L;
    }

    /**
     * returns the list of current active members in member list order
     *
     * @return unmodifiable list of current members
     */
    public synchronized List<Member> getCurrentMembers() {
        if (snapshot == null) return Collections.emptyList();
        return snapshot.getCurrentMembers();
    }

    /**
     * returns true if the current user has the group owner designation
     *
     * @return true if owner, false otherwise
     */
    public synchronized boolean currentUserIsGroupOwner() {
        return snapshot != null && snapshot.isOwner();
    }

    /**
     * finds a bill by its unique bill identifier
     *
     * @param billId the bill ID to search for
     * @return Optional containing the bill if found
     */
    public synchronized Optional<Bill> findBill(long billId) {
        if (snapshot == null) return Optional.empty();
        return snapshot.findBill(billId);
    }

    /**
     * returns true if the current user is authorized to confirm payments for the specified bill
     *
     * @param billId the bill ID to check
     * @return true if permitted to confirm payments, false otherwise
     */
    public synchronized boolean canConfirmPayments(long billId) {
        if (snapshot == null) return false;
        Optional<Bill> optBill = snapshot.findBill(billId);
        if (optBill.isEmpty()) return false;
        Bill bill = optBill.get();

        String currentMemberName = snapshot.getCurrentMemberName();
        if (InputValidator.namesEqual(currentMemberName, bill.getBillOwnerMemberName())) {
            return true;
        }

        if (snapshot.isOwner()) {
            for (Member m : snapshot.getMembers()) {
                if (InputValidator.namesEqual(m.getName(), bill.getBillOwnerMemberName())) {
                    if (m.hasLeft()) {
                        return true;
                    }
                    break;
                }
            }
        }
        return false;
    }

    /**
     * returns true if the current user is authorized to change the suggested date of the specified bill
     *
     * @param billId the bill ID to check
     * @return true if current user is the bill owner, false otherwise
     */
    public synchronized boolean canChangeDate(long billId) {
        if (snapshot == null) return false;
        Optional<Bill> optBill = snapshot.findBill(billId);
        if (optBill.isEmpty()) return false;
        return InputValidator.namesEqual(snapshot.getCurrentMemberName(), optBill.get().getBillOwnerMemberName());
    }

    /**
     * returns true if the current user is authorized to cancel the specified bill
     *
     * @param billId the bill ID to check
     * @return true if current user is the bill owner or the group owner, false otherwise
     */
    public synchronized boolean canCancelBill(long billId) {
        if (snapshot == null) return false;
        Optional<Bill> optBill = snapshot.findBill(billId);
        if (optBill.isEmpty()) return false;
        if (InputValidator.namesEqual(snapshot.getCurrentMemberName(), optBill.get().getBillOwnerMemberName())) {
            return true;
        }
        return snapshot.isOwner();
    }

    /**
     * updates the currently selected bill ID and notifies listeners if selection changed
     *
     * @param billId the ID of the selected bill, or null to clear selection
     */
    public synchronized void selectBill(Long billId) {
        if (!Objects.equals(this.selectedBillId, billId)) {
            this.selectedBillId = billId;
            notifyListeners();
        }
    }

    /**
     * returns an Optional containing the ID of the currently selected bill, if any
     *
     * @return Optional containing the selected bill ID
     */
    public synchronized Optional<Long> getSelectedBillId() {
        return Optional.ofNullable(selectedBillId);
    }
}
