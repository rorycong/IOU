package splitter.shared;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A share is attached to a specific membership, not merely a display name.
 *
 * <p>A share is what one member owes the bill owner for one bill. It is message data used by
 * both the client and the server, and it is immutable: confirming a payment does not change an
 * existing {@code BillShare}. The server stores the new state and the client receives a fresh
 * copy on its next refresh.
 *
 * <p>The {@linkplain #getMemberOrder() member order} identifies the membership the share
 * belongs to. It stays correct even if two members have similar names or someone leaves and
 * rejoins, which is why payments are confirmed by member order instead of by name.
 *
 * <p>Money is in integer cents and weights are in integer hundredths, never floating point
 * (GEN-9, PER-4, PER-5).
 */
public final class BillShare {
    private final int memberOrder;
    private final String memberName;
    private final int weightHundredths;
    private final long shareCents;
    private final boolean isConfirmed;
    private final Instant confirmedAt;

    /**
     * Creates a share that has no membership identifier. Kept for existing test fixtures and
     * older local files; the member order is set to -1, meaning "unknown".
     *
     * @param memberName       the member's name in this group; not null
     * @param weightHundredths the member's weight in hundredths (0 to 100)
     * @param shareCents       what the member owes, in cents
     * @param isConfirmed      {@code true} if the bill owner confirmed this share as Paid
     * @param confirmedAt      when payment was confirmed, or {@code null} if it has not been
     * @throws NullPointerException if {@code memberName} is null
     */
    public BillShare(String memberName, int weightHundredths, long shareCents,
                     boolean isConfirmed, Instant confirmedAt) {
        this(-1, memberName, weightHundredths, shareCents, isConfirmed, confirmedAt);
    }

    /**
     * Creates a share for a specific membership.
     *
     * @param memberOrder      the member's position in member list order, which identifies the
     *                         membership; -1 if unknown
     * @param memberName       the member's name in this group; not null
     * @param weightHundredths the member's weight in hundredths (0 to 100)
     * @param shareCents       what the member owes, in cents; 0 for a zero weight
     * @param isConfirmed      {@code true} if the bill owner confirmed this share as Paid
     * @param confirmedAt      when payment was confirmed, or {@code null} if it has not been
     * @throws NullPointerException if {@code memberName} is null
     */
    public BillShare(int memberOrder, String memberName, int weightHundredths, long shareCents,
                     boolean isConfirmed, Instant confirmedAt) {
        this.memberOrder = memberOrder;
        this.memberName = Objects.requireNonNull(memberName, "memberName cannot be null");
        this.weightHundredths = weightHundredths;
        this.shareCents = shareCents;
        this.isConfirmed = isConfirmed;
        this.confirmedAt = confirmedAt;
    }

    /**
     * Returns the position of the member in member list order, which identifies the membership
     * this share belongs to.
     *
     * @return the member order, or -1 if the share was created without one
     */
    public int getMemberOrder() { return memberOrder; }

    /**
     * Returns the name, in this group, of the member who owes this share.
     *
     * @return the member name; never null
     */
    public String getMemberName() { return memberName; }

    /**
     * Returns the member's weight for this bill.
     *
     * @return the weight in hundredths (0 to 100)
     */
    public int getWeightHundredths() { return weightHundredths; }

    /**
     * Returns the amount this member owes the bill owner for this bill.
     *
     * @return the share in cents; 0 when the member's weight is 0 (SPL-5)
     */
    public long getShareCents() { return shareCents; }

    /**
     * Returns whether the bill owner has confirmed this share as paid (shown as "Paid"). The
     * bill owner's own share, when above 0, is confirmed when the bill is created (BIL-35).
     *
     * @return {@code true} if Confirmed (Paid), {@code false} if Unconfirmed (Unpaid)
     */
    public boolean isConfirmed() { return isConfirmed; }

    /**
     * Returns when payment of this share was confirmed.
     *
     * @return the confirmation time, or an empty {@code Optional} if the share is not confirmed
     */
    public Optional<Instant> getConfirmedAt() { return Optional.ofNullable(confirmedAt); }

    /**
     * Returns when payment of this share was confirmed, as a nullable value for callers that
     * cannot use {@code Optional} (for example when writing the value to storage).
     *
     * @return the confirmation time, or {@code null} if the share is not confirmed
     */
    public Instant getConfirmedAtInstant() { return confirmedAt; }

    /**
     * Two shares are equal when all of their fields are equal.
     *
     * @param o the object to compare with
     * @return {@code true} if {@code o} is a {@code BillShare} with identical field values
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BillShare that)) return false;
        return memberOrder == that.memberOrder && weightHundredths == that.weightHundredths
                && shareCents == that.shareCents && isConfirmed == that.isConfirmed
                && memberName.equals(that.memberName) && Objects.equals(confirmedAt, that.confirmedAt);
    }

    /**
     * Returns a hash code consistent with {@link #equals(Object)}.
     *
     * @return the hash code built from all fields
     */
    @Override
    public int hashCode() {
        return Objects.hash(memberOrder, memberName, weightHundredths, shareCents, isConfirmed, confirmedAt);
    }
}
