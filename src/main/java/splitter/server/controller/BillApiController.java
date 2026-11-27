package splitter.server.controller;

import splitter.server.model.Group;
import splitter.server.model.GroupMember;
import splitter.server.model.GroupRepository;
import splitter.server.model.SplitCalculator;
import splitter.server.model.StorageException;
import splitter.shared.Bill;
import splitter.shared.BillShare;
import splitter.shared.FailureReasons;
import splitter.shared.GroupAccess;
import splitter.shared.InputValidator;
import splitter.shared.NewBill;
import splitter.shared.Result;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Controller for bill creation, date changes, payment confirmations, and bill cancellations.
 *
 * <p>This is a server-only controller. It receives requests from the client's
 * {@code ServerConnection} (through {@code ServerMain}) and answers each one with a
 * {@link Result}. It never throws to its caller: a {@link StorageException} or any other
 * unexpected exception becomes a failed {@code Result} with a reason (GEN-13, PER-9).
 *
 * <p>Every operation first asks the {@link AuthGuard} to authorize access to the group, so a
 * caller must present valid credentials, be a current member, and hold the group's current
 * code (USR-14, GRP-14, GRP-18). Operations that change data then use the
 * {@link GroupLockManager} so that only one change to a given group runs at a time (SYN-12),
 * and make their change through the {@link GroupRepository}. The server re-validates all input
 * itself and never trusts that the client already checked it (BIL-30).
 *
 * <p>All money is in integer cents and all weights are in integer hundredths (GEN-9).
 */
public class BillApiController {
    private final AuthGuard guard;
    private final GroupRepository groups;
    private final SplitCalculator splitter;
    private final GroupLockManager locks;
    private final Clock clock;

    /**
     * Creates a controller that uses the system clock to decide what "today" and "now" are.
     * This is the constructor the running server uses.
     *
     * @param guard    decides who the caller is and what they may do; not null
     * @param groups   loads and stores groups, bills and shares; not null
     * @param splitter turns a total and weights into shares in cents; not null
     * @param locks    makes sure only one change to a group runs at a time; not null
     * @throws NullPointerException if any argument is null
     */
    public BillApiController(AuthGuard guard, GroupRepository groups, SplitCalculator splitter, GroupLockManager locks) {
        this(guard, groups, splitter, locks, Clock.systemDefaultZone());
    }

    /**
     * Creates a controller with a chosen clock. Tests pass a fixed clock so that date rules
     * (DAT-4, DAT-10) and confirmation times can be checked repeatably.
     *
     * @param guard    decides who the caller is and what they may do; not null
     * @param groups   loads and stores groups, bills and shares; not null
     * @param splitter turns a total and weights into shares in cents; not null
     * @param locks    makes sure only one change to a group runs at a time; not null
     * @param clock    the source of the current date and time; not null
     * @throws NullPointerException if any argument is null
     */
    public BillApiController(AuthGuard guard, GroupRepository groups, SplitCalculator splitter,
                             GroupLockManager locks, Clock clock) {
        this.guard = Objects.requireNonNull(guard, "AuthGuard cannot be null");
        this.groups = Objects.requireNonNull(groups, "GroupRepository cannot be null");
        this.splitter = Objects.requireNonNull(splitter, "SplitCalculator cannot be null");
        this.locks = Objects.requireNonNull(locks, "GroupLockManager cannot be null");
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null");
    }

    /**
     * Records a new bill in the caller's group (BIL-8, BIL-30 to BIL-35, SPL-1 to SPL-9).
     *
     * <p>Steps, in order:
     * <ol>
     *   <li>Authorize the caller as a current member of the group.</li>
     *   <li>Validate the description (not blank after stripping whitespace), the total (greater
     *       than 0), the suggested date (if any, not before today) and that the weights sum to
     *       exactly 1.00.</li>
     *   <li>Lock the group, reload it, and check that the weights name exactly the current
     *       members: none missing, none extra, none for a member who has left.</li>
     *   <li>Ask the {@link SplitCalculator} for each member's share, build a {@link Bill} owned by
     *       the caller, and store it. The caller's own share, if above 0, is recorded as already
     *       Confirmed (BIL-35).</li>
     *   <li>Unlock the group, whether or not the change succeeded.</li>
     * </ol>
     *
     * @param access the caller's credentials, the group id and the group code; not null
     * @param bill   the bill as the client submitted it; if null the request fails
     * @return a successful {@code Result} holding the new bill's id, or a failed {@code Result}
     *         with the reason when the caller is not authorized, the bill is invalid, or storage
     *         fails. Nothing is saved on failure.
     */
    public Result<Long> createBill(GroupAccess access, NewBill bill) {
        try {
            if (bill == null) {
                return Result.fail("Bill cannot be null");
            }
            Result<Group> authGroup = guard.authorizeGroupAccess(access);
            if (!authGroup.isSuccess()) {
                return Result.fail(authGroup.getFailureReason());
            }
            Group initialGroup = authGroup.getData();
            String username = access.getCredentials().getUsername();
            GroupMember callerMember = initialGroup.findCurrentMemberByUsername(username).orElseThrow();

            Result<String> validDesc = InputValidator.validateName(bill.getDescription(), "Description");
            if (!validDesc.isSuccess()) {
                return Result.fail(validDesc.getFailureReason());
            }

            if (bill.getTotalCents() <= 0) {
                return Result.fail("Amount must be greater than zero");
            }

            if (bill.getSuggestedDate().isPresent()) {
                LocalDate today = LocalDate.now(clock);
                if (!InputValidator.isNotInPast(bill.getSuggestedDateValue(), today)) {
                    return Result.fail("Suggested date cannot be in the past");
                }
            }

            Result<Void> weightsSum = InputValidator.validateWeightsSum(bill.getWeightsHundredths().values());
            if (!weightsSum.isSuccess()) {
                return Result.fail(weightsSum.getFailureReason());
            }

            locks.lock(initialGroup.getId());
            try {
                Group group = groups.loadGroup(initialGroup.getId()).orElseThrow(() -> new StorageException(FailureReasons.GROUP_NOT_FOUND));
                List<GroupMember> currentMembers = group.currentMembersInOrder();

                // Weights must name exactly the current members
                if (bill.getWeightsHundredths().size() != currentMembers.size()) {
                    return Result.fail("Weights must match current members");
                }
                for (GroupMember m : currentMembers) {
                    if (!bill.getWeightsHundredths().containsKey(m.getName())) {
                        return Result.fail("Missing weight for member: " + m.getName());
                    }
                }
                for (String wName : bill.getWeightsHundredths().keySet()) {
                    if (group.findCurrentMemberByName(wName).isEmpty()) {
                        return Result.fail("Weight specified for non-current member: " + wName);
                    }
                }

                Map<String, Long> sharesMap = splitter.computeShares(bill.getTotalCents(), bill.getWeightsHundredths());
                List<BillShare> sharesList = new ArrayList<>();
                Instant now = Instant.now(clock);

                for (GroupMember m : currentMembers) {
                    String mName = m.getName();
                    int weight = bill.getWeightsHundredths().get(mName);
                    long shareCents = sharesMap.getOrDefault(mName, 0L);
                    boolean isCaller = InputValidator.namesEqual(mName, callerMember.getName());
                    boolean isConfirmed = isCaller && shareCents > 0;
                    Instant confirmedAt = isConfirmed ? now : null;
                    sharesList.add(new BillShare(mName, weight, shareCents, isConfirmed, confirmedAt));
                }

                Bill newBill = new Bill(0, validDesc.getData(), bill.getTotalCents(),
                        callerMember.getName(), now, bill.getSuggestedDateValue(), sharesList);

                long billId = groups.addBill(group.getId(), newBill);
                return Result.ok(billId);
            } finally {
                locks.unlock(initialGroup.getId());
            }
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Sets or clears a bill's suggested pay-back date (DAT-1, DAT-3, DAT-4, DAT-7 to DAT-9).
     * Only the bill owner may do this. Changing the date never changes any share or payment
     * status.
     *
     * @param access  the caller's credentials, the group id and the group code; not null
     * @param billId  the id of the bill to change
     * @param newDate the new date, which must not be before today; {@code null} clears the date
     * @return a successful {@code Result} with no payload, or a failed {@code Result} with the
     *         reason: the caller is not authorized or is not the bill owner, the bill was not
     *         found ({@link FailureReasons#BILL_NOT_FOUND}), the date is in the past, or storage
     *         failed
     */
    public Result<Void> changeSuggestedDate(GroupAccess access, long billId, LocalDate newDate) {
        try {
            Result<Group> authGroup = guard.authorizeGroupAccess(access);
            if (!authGroup.isSuccess()) {
                return Result.fail(authGroup.getFailureReason());
            }
            Group group = authGroup.getData();
            Optional<Bill> optBill = group.findBill(billId);
            if (optBill.isEmpty()) {
                return Result.fail(FailureReasons.BILL_NOT_FOUND);
            }
            Bill bill = optBill.get();

            Result<Void> reqOwner = guard.requireBillOwner(group, bill, access.getCredentials().getUsername());
            if (!reqOwner.isSuccess()) {
                return Result.fail(reqOwner.getFailureReason());
            }

            if (newDate != null) {
                LocalDate today = LocalDate.now(clock);
                if (!InputValidator.isNotInPast(newDate, today)) {
                    return Result.fail("Suggested date cannot be in the past");
                }
            }

            locks.lock(group.getId());
            try {
                boolean ok = groups.setBillDate(group.getId(), billId, newDate);
                if (!ok) {
                    return Result.fail(FailureReasons.BILL_NOT_FOUND);
                }
                return Result.ok();
            } finally {
                locks.unlock(group.getId());
            }
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Records that one member's share of a bill was paid (PAY-1, PAY-4 to PAY-8, PAY-11,
     * PAY-12, MEM-26, MEM-27). This only records the bill owner's statement that payment was
     * received; the system never moves money. A confirmation cannot be undone.
     *
     * <p>The caller must be the bill owner, or the group owner while the bill owner has left the
     * group. Confirming one share never changes any other share. The share is checked again
     * after the group is locked and reloaded, so two simultaneous confirmations of the same
     * share produce exactly one success.
     *
     * @param access     the caller's credentials, the group id and the group code; not null
     * @param billId     the id of the bill
     * @param memberName the name, in this group, of the member whose share was paid; compared
     *                   ignoring letter case. A former member's share can still be confirmed.
     * @return a successful {@code Result} with no payload, or a failed {@code Result} with the
     *         reason: the caller is not authorized or may not confirm, the bill was not found,
     *         no share exists for that member, the share was already confirmed
     *         ({@link FailureReasons#ALREADY_CONFIRMED}), or storage failed
     */
    public Result<Void> confirmPayment(GroupAccess access, long billId, String memberName) {
        try {
            Result<Group> authGroup = guard.authorizeGroupAccess(access);
            if (!authGroup.isSuccess()) {
                return Result.fail(authGroup.getFailureReason());
            }
            Group group = authGroup.getData();
            Optional<Bill> optBill = group.findBill(billId);
            if (optBill.isEmpty()) {
                return Result.fail(FailureReasons.BILL_NOT_FOUND);
            }
            Bill bill = optBill.get();

            Result<Void> reqAuth = guard.requireMayConfirmPayment(group, bill, access.getCredentials().getUsername());
            if (!reqAuth.isSuccess()) {
                return Result.fail(reqAuth.getFailureReason());
            }

            Optional<BillShare> optShare = bill.findShare(memberName);
            if (optShare.isEmpty()) {
                return Result.fail("Share not found for member: " + memberName);
            }
            if (optShare.get().isConfirmed()) {
                return Result.fail(FailureReasons.ALREADY_CONFIRMED);
            }

            locks.lock(group.getId());
            try {
                Group reloaded = groups.loadGroup(group.getId()).orElseThrow(() -> new StorageException(FailureReasons.GROUP_NOT_FOUND));
                Optional<Bill> reloadedBill = reloaded.findBill(billId);
                if (reloadedBill.isEmpty()) {
                    return Result.fail(FailureReasons.BILL_NOT_FOUND);
                }
                Optional<BillShare> reloadedShare = reloadedBill.get().findShare(memberName);
                if (reloadedShare.isEmpty() || reloadedShare.get().isConfirmed()) {
                    return Result.fail(FailureReasons.ALREADY_CONFIRMED);
                }

                boolean ok = groups.confirmShare(group.getId(), billId, memberName, Instant.now(clock));
                if (!ok) {
                    return Result.fail(FailureReasons.BILL_NOT_FOUND);
                }
                return Result.ok();
            } finally {
                locks.unlock(group.getId());
            }
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Permanently deletes one bill with its weights, shares and payment statuses (CAN-12,
     * CAN-18 to CAN-21, CAN-24). Only the bill owner or the group owner may do this. A bill
     * whose owner has left can still be cancelled by the group owner. No other bill, member, or
     * group setting changes.
     *
     * @param access the caller's credentials, the group id and the group code; not null
     * @param billId the id of the bill to delete
     * @return a successful {@code Result} with no payload, or a failed {@code Result} with the
     *         reason: the caller is not authorized or is neither the bill owner nor the group
     *         owner, the bill no longer exists ({@link FailureReasons#BILL_NOT_FOUND}), or
     *         storage failed
     */
    public Result<Void> cancelBill(GroupAccess access, long billId) {
        try {
            Result<Group> authGroup = guard.authorizeGroupAccess(access);
            if (!authGroup.isSuccess()) {
                return Result.fail(authGroup.getFailureReason());
            }
            Group group = authGroup.getData();
            Optional<Bill> optBill = group.findBill(billId);
            if (optBill.isEmpty()) {
                return Result.fail(FailureReasons.BILL_NOT_FOUND);
            }
            Bill bill = optBill.get();

            Result<Void> reqAuth = guard.requireBillOwnerOrGroupOwner(group, bill, access.getCredentials().getUsername());
            if (!reqAuth.isSuccess()) {
                return Result.fail(reqAuth.getFailureReason());
            }

            locks.lock(group.getId());
            try {
                boolean ok = groups.deleteBill(group.getId(), billId);
                if (!ok) {
                    return Result.fail(FailureReasons.BILL_NOT_FOUND);
                }
                return Result.ok();
            } finally {
                locks.unlock(group.getId());
            }
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Permanently deletes every bill of the group, whether open or settled (OWN-7, CAN-7,
     * CAN-8, CAN-10). Only the group owner may do this. The group's name, code, members, member
     * list order and owner are left unchanged.
     *
     * @param access the caller's credentials, the group id and the group code; not null
     * @return a successful {@code Result} with no payload, or a failed {@code Result} with the
     *         reason: the caller is not authorized, is not the group owner, or storage failed
     */
    public Result<Void> cancelAllBills(GroupAccess access) {
        try {
            Result<Group> authGroup = guard.authorizeGroupAccess(access);
            if (!authGroup.isSuccess()) {
                return Result.fail(authGroup.getFailureReason());
            }
            Group group = authGroup.getData();
            Result<Void> reqOwner = guard.requireGroupOwner(group, access.getCredentials().getUsername());
            if (!reqOwner.isSuccess()) {
                return Result.fail(reqOwner.getFailureReason());
            }

            locks.lock(group.getId());
            try {
                groups.deleteAllBills(group.getId());
                return Result.ok();
            } finally {
                locks.unlock(group.getId());
            }
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        }
    }
}