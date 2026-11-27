package splitter.shared;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Bill with calculated shares, owner name, creation timestamp, and optional suggested date.
 *
 * <p>This is message data shared by the client and the server. The server's
 * {@code BillApiController} creates it, the {@code GroupRepository} stores and loads it, and
 * the client's {@code GroupModel} holds it so the bill views and {@code OutstandingModel} can
 * read it. Instances are immutable: a change such as confirming a payment or changing the date
 * is stored by the repository and arrives on the client as a new {@code Bill} on the next
 * refresh.
 *
 * <p>Money is in integer cents (GEN-9). The shares are stored with the bill, so later changes
 * to the group's member list do not change them (SPL-8).
 */
public final class Bill {
    private final long id;
    private final String description;
    private final long totalCents;
    private final String billOwnerMemberName;
    private final Instant createdAt;
    private final LocalDate suggestedDate;
    private final List<BillShare> shares;

    /**
     * Creates a bill.
     *
     * <p>The share list is copied, so later changes to the list passed in do not affect this
     * bill.
     *
     * @param id                  the bill's id; the server assigns the real id when the bill is
     *                            stored, so a bill that has not been stored yet uses 0
     * @param description         what the bill is for, with surrounding whitespace already
     *                            removed; not null
     * @param totalCents          the total amount in cents
     * @param billOwnerMemberName the name, in this group, of the member who created the bill;
     *                            not null
     * @param createdAt           when the bill was created; not null
     * @param suggestedDate       the suggested pay-back date, or {@code null} for none
     * @param shares              one share per member who was a current member at creation, in
     *                            member list order
     * @throws NullPointerException if {@code description}, {@code billOwnerMemberName},
     *                              {@code createdAt} or {@code shares} is null
     */
    public Bill(long id, String description, long totalCents, String billOwnerMemberName,
                Instant createdAt, LocalDate suggestedDate, List<BillShare> shares) {
        this.id = id;
        this.description = Objects.requireNonNull(description, "description cannot be null");
        this.totalCents = totalCents;
        this.billOwnerMemberName = Objects.requireNonNull(billOwnerMemberName, "billOwnerMemberName cannot be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt cannot be null");
        this.suggestedDate = suggestedDate;
        this.shares = Collections.unmodifiableList(new ArrayList<>(shares));
    }

    /**
     * Returns the bill's id.
     *
     * @return the id assigned by the server when the bill was stored
     */
    public long getId() {
        return id;
    }

    /**
     * Returns what the bill is for.
     *
     * @return the description with leading and trailing whitespace removed (BIL-34)
     */
    public String getDescription() {
        return description;
    }

    /**
     * Returns the total amount of the bill.
     *
     * @return the total in cents
     */
    public long getTotalCents() {
        return totalCents;
    }

    /**
     * Returns the name of the bill owner, the member who created the bill and who confirms
     * when other members have paid their shares. The member may since have left the group.
     *
     * @return the bill owner's name in this group; never null
     */
    public String getBillOwnerMemberName() {
        return billOwnerMemberName;
    }

    /**
     * Returns when the server recorded the bill. Bills are listed newest first by this time.
     *
     * @return the creation time; never null
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns the suggested pay-back date. The date is advisory only (DAT-10).
     *
     * @return the date, or an empty {@code Optional} if the bill has none
     */
    public Optional<LocalDate> getSuggestedDate() {
        return Optional.ofNullable(suggestedDate);
    }

    /**
     * Returns the suggested pay-back date as a nullable value, for callers that cannot use
     * {@code Optional} (for example when writing the value to storage).
     *
     * @return the date, or {@code null} if the bill has none
     */
    public LocalDate getSuggestedDateValue() {
        return suggestedDate;
    }

    /**
     * Returns every share of the bill, including shares of 0 cents.
     *
     * @return an unmodifiable list of shares in member list order
     */
    public List<BillShare> getShares() {
        return shares;
    }

    /**
     * Finds one member's share of this bill. Names are compared ignoring letter case, the same
     * rule used for member names everywhere else.
     *
     * @param memberName the member's name in this group
     * @return the member's share, or an empty {@code Optional} if the bill has no share under
     *         that name (for example because the member joined after the bill was created)
     */
    public Optional<BillShare> findShare(String memberName) {
        for (BillShare share : shares) {
            if (InputValidator.namesEqual(share.getMemberName(), memberName)) {
                return Optional.of(share);
            }
        }
        return Optional.empty();
    }

    /**
     * Returns whether every share that has an amount is confirmed. Shares of 0 cents are
     * ignored. The bill owner's own share is confirmed when the bill is created, so it never
     * keeps a bill open.
     *
     * @return {@code true} if no share of more than 0 cents is still Unpaid (the bill is
     *         "Settled"), {@code false} otherwise (the bill is "Open")
     */
    public boolean isFullyPaid() {
        for (BillShare share : shares) {
            if (share.getShareCents() > 0 && !share.isConfirmed()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Counts the confirmed shares that have an amount above 0 cents.
     *
     * <p>Note that this includes the bill owner's own share, which is confirmed at creation
     * (BIL-35). The "n of m paid" text in the Bills area (BLD-3) counts only shares owed by
     * members other than the bill owner, so a view that shows that text must not use this
     * method together with {@link #getPayableSharesCount()} unchanged; it should leave out the
     * owner's own share from both counts.
     *
     * @return the number of shares with {@code shareCents > 0} that are confirmed
     */
    public int getPaidSharesCount() {
        int count = 0;
        for (BillShare share : shares) {
            if (share.getShareCents() > 0 && share.isConfirmed()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Counts the shares that have an amount above 0 cents, whether confirmed or not.
     *
     * <p>Like {@link #getPaidSharesCount()}, this includes the bill owner's own share when it
     * is above 0 cents.
     *
     * @return the number of shares with {@code shareCents > 0}
     */
    public int getPayableSharesCount() {
        int count = 0;
        for (BillShare share : shares) {
            if (share.getShareCents() > 0) {
                count++;
            }
        }
        return count;
    }

    /**
     * Two bills are equal when all of their fields, including their shares, are equal.
     *
     * @param o the object to compare with
     * @return {@code true} if {@code o} is a {@code Bill} with identical field values
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Bill)) return false;
        Bill bill = (Bill) o;
        return id == bill.id &&
                totalCents == bill.totalCents &&
                Objects.equals(description, bill.description) &&
                Objects.equals(billOwnerMemberName, bill.billOwnerMemberName) &&
                Objects.equals(createdAt, bill.createdAt) &&
                Objects.equals(suggestedDate, bill.suggestedDate) &&
                Objects.equals(shares, bill.shares);
    }

    /**
     * Returns a hash code consistent with {@link #equals(Object)}.
     *
     * @return the hash code built from all fields
     */
    @Override
    public int hashCode() {
        return Objects.hash(id, description, totalCents, billOwnerMemberName, createdAt, suggestedDate, shares);
    }
}