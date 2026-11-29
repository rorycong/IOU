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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Handles bill creation, payment confirmations, dates, and cancellations.
 *
 * <p>This is a server-only controller. It receives requests from the browser through
 * {@code ServerMain} and answers each one with a {@link Result}. It never throws to its
 * caller: a {@link StorageException} or any other unexpected exception becomes a failed
 * {@code Result} with a reason (GEN-13, PER-9).
 *
 * <p>Every operation follows the same order (review checklist R4):
 * <ol>
 *   <li>Ask the {@link AuthGuard} to authorize access to the group, so the caller must present
 *       valid credentials, be a current member and hold the group's current code
 *       (USR-14, GRP-14, GRP-18).</li>
 *   <li>Lock the group with the {@link GroupLockManager}, so only one change to a given group
 *       runs at a time (SYN-12).</li>
 *   <li>Authorize again and reload the group, so the checks use the latest state.</li>
 *   <li>Make one repository call.</li>
 *   <li>Unlock the group in a {@code finally} block, whether or not the change succeeded.</li>
 * </ol>
 *
 * <p>The server re-validates all input itself and never trusts that the client already checked
 * it (BIL-30). Money is in integer cents and weights are in integer hundredths (GEN-9).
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
    public BillApiController(AuthGuard guard, GroupRepository groups, SplitCalculator splitter,
                             GroupLockManager locks) {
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
        this.guard = Objects.requireNonNull(guard);
        this.groups = Objects.requireNonNull(groups);
        this.splitter = Objects.requireNonNull(splitter);
        this.locks = Objects.requireNonNull(locks);
        this.clock = Objects.requireNonNull(clock);
    }

    /**
     * Records a new bill in the caller's group (BIL-8, BIL-30 to BIL-35, SPL-1 to SPL-9).
     *
     * <p>The checks that do not depend on who is in the group run first: the description is
     * not blank, the total is above 0, the suggested date (if any) is not before today, and
     * the weights sum to exactly 1.00. Then the group is locked and authorization is repeated
     * against the latest group state, and:
     * <ul>
     *   <li>there must be exactly one weight per current member;</li>
     *   <li>the weights are rebuilt in member list order, matching names ignoring letter case,
     *       because the order the client sent them in is not trusted;</li>
     *   <li>each weight must be between 0 and 100 hundredths, and no weight may be given to a
     *       person who is not a current member;</li>
     *   <li>the weights must still sum to exactly 1.00.</li>
     * </ul>
     * The {@link SplitCalculator} then produces the shares, and the bill is stored with the
     * caller as bill owner. The caller's own share, if above 0, is recorded as already
     * Confirmed (BIL-35).
     *
     * @param access the caller's credentials, the group id and the group code
     * @param bill   the bill as the client submitted it; if null the request fails
     * @return a successful {@code Result} holding the new bill's id, or a failed {@code Result}
     *         with the reason when the caller is not authorized, the bill is invalid, or
     *         storage fails. Nothing is saved on failure.
     */
    public Result<Long> createBill(GroupAccess access, NewBill bill) {
        if (bill == null) return Result.fail("Bill cannot be null");
        Result<Group> initialAuthorization = guard.authorizeGroupAccess(access);
        if (!initialAuthorization.isSuccess()) return Result.fail(initialAuthorization.getFailureReason());

        Result<String> description = InputValidator.validateName(bill.getDescription(), "Description");
        if (!description.isSuccess()) return Result.fail(description.getFailureReason());
        if (bill.getTotalCents() <= 0) return Result.fail("Amount must be greater than zero");
        if (bill.getSuggestedDateValue() != null
                && !InputValidator.isNotInPast(bill.getSuggestedDateValue(), LocalDate.now(clock))) {
            return Result.fail("Suggested date cannot be in the past");
        }
        Result<Void> validWeights = InputValidator.validateWeightsSum(
                bill.getWeightsHundredths() == null ? null : bill.getWeightsHundredths().values());
        if (!validWeights.isSuccess()) return Result.fail(validWeights.getFailureReason());

        long groupId = initialAuthorization.getData().getId();
        locks.lock(groupId);
        try {
            // Re-check the user and group code after locking, against the latest group state.
            Result<Group> authorization = guard.authorizeGroupAccess(access);
            if (!authorization.isSuccess()) return Result.fail(authorization.getFailureReason());
            Group group = authorization.getData();
            String username = access.getCredentials().getUsername();
            GroupMember caller = group.findCurrentMemberByUsername(username).orElse(null);
            if (caller == null) return Result.fail(FailureReasons.NOT_A_MEMBER);

            List<GroupMember> currentMembers = group.currentMembersInOrder();
            if (bill.getWeightsHundredths().size() != currentMembers.size()) {
                return Result.fail("Weights must match current members");
            }

            // Rebuild the map in member-list order; client JSON/map ordering is not trusted.
            Map<String, Integer> orderedWeights = new LinkedHashMap<>();
            for (GroupMember member : currentMembers) {
                Integer weight = findWeight(bill.getWeightsHundredths(), member.getName());
                if (weight == null) return Result.fail("Missing or invalid weight for member: " + member.getName());
                if (weight < 0 || weight > 100) {
                    return Result.fail("Weight for " + member.getName() + " must be between 0.00 and 1.00");
                }
                orderedWeights.put(member.getName(), weight);
            }
            for (String submittedName : bill.getWeightsHundredths().keySet()) {
                if (currentMembers.stream().noneMatch(member -> InputValidator.namesEqual(member.getName(), submittedName))) {
                    return Result.fail("Weight specified for non-current member: " + submittedName);
                }
            }
            Result<Void> orderedSum = InputValidator.validateWeightsSum(orderedWeights.values());
            if (!orderedSum.isSuccess()) return Result.fail(orderedSum.getFailureReason());

            Map<String, Long> shares = splitter.computeShares(bill.getTotalCents(), orderedWeights);
            List<BillShare> billShares = new ArrayList<>();
            Instant now = Instant.now(clock);
            for (GroupMember member : currentMembers) {
                long shareCents = shares.getOrDefault(member.getName(), 0L);
                boolean ownerShare = member.getUsername().equalsIgnoreCase(username) && shareCents > 0;
                billShares.add(new BillShare(member.getMemberOrder(), member.getName(),
                        orderedWeights.get(member.getName()), shareCents, ownerShare, ownerShare ? now : null));
            }

            Bill createdBill = new Bill(0, description.getData(), bill.getTotalCents(), caller.getName(),
                    caller.getUsername(), caller.getMemberOrder(), now, bill.getSuggestedDateValue(), billShares);
            return Result.ok(groups.addBill(groupId, createdBill));
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        } finally {
            locks.unlock(groupId);
        }
    }

    /**
     * Sets or clears a bill's suggested pay-back date (DAT-1, DAT-3, DAT-4, DAT-7 to DAT-9).
     * Only the bill owner may do this. Changing the date never changes any share or payment
     * status.
     *
     * @param access  the caller's credentials, the group id and the group code
     * @param billId  the id of the bill to change
     * @param newDate the new date, which must not be before today; {@code null} clears the date
     * @return a successful {@code Result} with no payload, or a failed {@code Result} with the
     *         reason: the caller is not authorized or is not the bill owner, the bill was not
     *         found ({@link FailureReasons#BILL_NOT_FOUND}), the date is in the past, or
     *         storage failed
     */
    public Result<Void> changeSuggestedDate(GroupAccess access, long billId, LocalDate newDate) {
        Result<Group> initial = guard.authorizeGroupAccess(access);
        if (!initial.isSuccess()) return Result.fail(initial.getFailureReason());
        long groupId = initial.getData().getId();

        locks.lock(groupId);
        try {
            Result<Group> authorization = guard.authorizeGroupAccess(access);
            if (!authorization.isSuccess()) return Result.fail(authorization.getFailureReason());
            Group group = authorization.getData();
            Bill bill = group.findBill(billId).orElse(null);
            if (bill == null) return Result.fail(FailureReasons.BILL_NOT_FOUND);

            Result<Void> ownerCheck = guard.requireBillOwner(group, bill, access.getCredentials().getUsername());
            if (!ownerCheck.isSuccess()) return Result.fail(ownerCheck.getFailureReason());
            if (newDate != null && !InputValidator.isNotInPast(newDate, LocalDate.now(clock))) {
                return Result.fail("Suggested date cannot be in the past");
            }
            return groups.setBillDate(groupId, billId, newDate)
                    ? Result.ok() : Result.fail(FailureReasons.BILL_NOT_FOUND);
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        } finally {
            locks.unlock(groupId);
        }
    }

    /**
     * Records that one member's share of a bill was paid (PAY-1, PAY-4 to PAY-8, PAY-11,
     * PAY-12, MEM-26, MEM-27). This only records the bill owner's statement that payment was
     * received; the system never moves money, and a confirmation cannot be undone.
     *
     * <p>The caller must be the bill owner, or the group owner while the bill owner has left
     * the group. Confirming one share never changes any other share. The share is identified
     * by member order, so a former member's share can still be confirmed. When two people try
     * to confirm the same share at once, exactly one succeeds and the other is told the share
     * was already confirmed.
     *
     * @param access      the caller's credentials, the group id and the group code
     * @param billId      the id of the bill
     * @param memberOrder the member order of the member whose share was paid
     * @return a successful {@code Result} with no payload, or a failed {@code Result} with the
     *         reason: the caller is not authorized or may not confirm, the bill was not found,
     *         the member has no share above 0 cents on this bill, the share was already
     *         confirmed ({@link FailureReasons#ALREADY_CONFIRMED}), or storage failed
     */
    public Result<Void> confirmPayment(GroupAccess access, long billId, int memberOrder) {
        Result<Group> initial = guard.authorizeGroupAccess(access);
        if (!initial.isSuccess()) return Result.fail(initial.getFailureReason());
        long groupId = initial.getData().getId();

        locks.lock(groupId);
        try {
            Result<Group> authorization = guard.authorizeGroupAccess(access);
            if (!authorization.isSuccess()) return Result.fail(authorization.getFailureReason());
            Group group = authorization.getData();
            Bill bill = group.findBill(billId).orElse(null);
            if (bill == null) return Result.fail(FailureReasons.BILL_NOT_FOUND);

            Result<Void> permission = guard.requireMayConfirmPayment(group, bill, access.getCredentials().getUsername());
            if (!permission.isSuccess()) return Result.fail(permission.getFailureReason());

            Optional<BillShare> share = bill.findShare(memberOrder);
            if (share.isEmpty() || share.get().getShareCents() <= 0) {
                return Result.fail("Share not found for member order: " + memberOrder);
            }
            if (share.get().isConfirmed()) return Result.fail(FailureReasons.ALREADY_CONFIRMED);

            boolean confirmed = groups.confirmShare(groupId, billId, memberOrder, Instant.now(clock));
            return confirmed ? Result.ok() : Result.fail(FailureReasons.ALREADY_CONFIRMED);
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        } finally {
            locks.unlock(groupId);
        }
    }

    /**
     * Compatibility overload for tests and older clients that identify shares by name. It
     * finds the share by name (ignoring letter case) and then confirms it by member order, so
     * all the rules of {@link #confirmPayment(GroupAccess, long, int)} apply.
     *
     * @param access     the caller's credentials, the group id and the group code
     * @param billId     the id of the bill
     * @param memberName the name, in this group, of the member whose share was paid
     * @return the same results as {@link #confirmPayment(GroupAccess, long, int)}, plus a
     *         failure when no share exists under that name or the share has no stable member
     *         order
     */
    public Result<Void> confirmPayment(GroupAccess access, long billId, String memberName) {
        Result<Group> authorized = guard.authorizeGroupAccess(access);
        if (!authorized.isSuccess()) return Result.fail(authorized.getFailureReason());
        Bill bill = authorized.getData().findBill(billId).orElse(null);
        if (bill == null) return Result.fail(FailureReasons.BILL_NOT_FOUND);
        Optional<BillShare> share = bill.findShare(memberName);
        if (share.isEmpty()) return Result.fail("Share not found for member: " + memberName);
        if (share.get().getMemberOrder() >= 0) {
            return confirmPayment(access, billId, share.get().getMemberOrder());
        }
        return Result.fail("This share has no stable membership identifier");
    }

    /**
     * Permanently deletes one bill with its weights, shares and payment statuses (CAN-12,
     * CAN-18 to CAN-21, CAN-24). Only the bill owner or the group owner may do this, so a bill
     * whose owner has left can still be cancelled by the group owner. No other bill, member or
     * group setting changes.
     *
     * @param access the caller's credentials, the group id and the group code
     * @param billId the id of the bill to delete
     * @return a successful {@code Result} with no payload, or a failed {@code Result} with the
     *         reason: the caller is not authorized or is neither the bill owner nor the group
     *         owner, the bill no longer exists ({@link FailureReasons#BILL_NOT_FOUND}), or
     *         storage failed
     */
    public Result<Void> cancelBill(GroupAccess access, long billId) {
        Result<Group> initial = guard.authorizeGroupAccess(access);
        if (!initial.isSuccess()) return Result.fail(initial.getFailureReason());
        long groupId = initial.getData().getId();

        locks.lock(groupId);
        try {
            Result<Group> authorization = guard.authorizeGroupAccess(access);
            if (!authorization.isSuccess()) return Result.fail(authorization.getFailureReason());
            Group group = authorization.getData();
            Bill bill = group.findBill(billId).orElse(null);
            if (bill == null) return Result.fail(FailureReasons.BILL_NOT_FOUND);

            Result<Void> permission = guard.requireBillOwnerOrGroupOwner(
                    group, bill, access.getCredentials().getUsername());
            if (!permission.isSuccess()) return Result.fail(permission.getFailureReason());
            return groups.deleteBill(groupId, billId)
                    ? Result.ok() : Result.fail(FailureReasons.BILL_NOT_FOUND);
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        } finally {
            locks.unlock(groupId);
        }
    }

    /**
     * Permanently deletes every bill of the group, whether open or settled (OWN-7, CAN-7,
     * CAN-8, CAN-10). Only the group owner may do this. The group's name, code, members, member
     * list order and owner are left unchanged.
     *
     * @param access the caller's credentials, the group id and the group code
     * @return a successful {@code Result} with no payload, or a failed {@code Result} with the
     *         reason: the caller is not authorized, is not the group owner, or storage failed
     */
    public Result<Void> cancelAllBills(GroupAccess access) {
        Result<Group> initial = guard.authorizeGroupAccess(access);
        if (!initial.isSuccess()) return Result.fail(initial.getFailureReason());
        long groupId = initial.getData().getId();

        locks.lock(groupId);
        try {
            Result<Group> authorization = guard.authorizeGroupAccess(access);
            if (!authorization.isSuccess()) return Result.fail(authorization.getFailureReason());
            Group group = authorization.getData();
            Result<Void> ownerCheck = guard.requireGroupOwner(group, access.getCredentials().getUsername());
            if (!ownerCheck.isSuccess()) return Result.fail(ownerCheck.getFailureReason());
            groups.deleteAllBills(groupId);
            return Result.ok();
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        } finally {
            locks.unlock(groupId);
        }
    }

    /**
     * Looks up one member's weight in the submitted map, comparing names ignoring letter case.
     *
     * @param weights    the weights as the client submitted them, keyed by member name
     * @param memberName the member's name in this group
     * @return the weight in hundredths, or {@code null} if there is no weight for that member
     *         or if more than one submitted name matches it (which would be ambiguous)
     */
    private Integer findWeight(Map<String, Integer> weights, String memberName) {
        if (weights == null) return null;
        Integer found = null;
        for (Map.Entry<String, Integer> entry : weights.entrySet()) {
            if (InputValidator.namesEqual(entry.getKey(), memberName)) {
                if (found != null) return null;
                found = entry.getValue();
            }
        }
        return found;
    }
}
