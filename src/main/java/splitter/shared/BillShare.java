package splitter.shared;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Share of a bill owed by one member: member name, weight in hundredths, share in cents,
 * confirmation status, and optional confirmation timestamp.
 *
 * <p>This is message data shared by the client and the server. Instances are immutable, so
 * confirming a payment never changes an existing {@code BillShare}; the server stores a new
 * state through the repository and the client receives a fresh copy on its next refresh.
 *
 * <p>All money is in integer cents and all weights are in integer hundredths, never floating
 * point (GEN-9, PER-4, PER-5).
 */
public final class BillShare {
    private final String memberName;
    private final int weightHundredths;
    private final long shareCents;
    private final boolean isConfirmed;
    private final Instant confirmedAt;

    /**
     * Creates a share.
     *
     * @param memberName       the name, in this group, of the member who owes this share; not null
     * @param weightHundredths the member's weight in hundredths, from 0 (0.00) to 100 (1.00)
     * @param shareCents       the amount this member owes the bill owner, in cents; 0 for a zero weight
     * @param isConfirmed      {@code true} if the bill owner has confirmed this share as Paid
     * @param confirmedAt      when payment was confirmed, or {@code null} if it has not been
     * @throws NullPointerException if {@code memberName} is null
     */
    public BillShare(String memberName, int weightHundredths, long shareCents, boolean isConfirmed, Instant confirmedAt) {
        this.memberName = Objects.requireNonNull(memberName, "memberName cannot be null");
        this.weightHundredths = weightHundredths;
        this.shareCents = shareCents;
        this.isConfirmed = isConfirmed;
        this.confirmedAt = confirmedAt;
    }

    /**
     * Returns the name, in this group, of the member who owes this share.
     *
     * @return the member name; never null
     */
    public String getMemberName() {
        return memberName;
    }

    /**
     * Returns the member's weight for this bill.
     *
     * @return the weight in hundredths (0 to 100)
     */
    public int getWeightHundredths() {
        return weightHundredths;
    }

    /**
     * Returns the amount this member owes the bill owner for this bill.
     *
     * @return the share in cents; 0 when the member's weight is 0 (SPL-5)
     */
    public long getShareCents() {
        return shareCents;
    }

    /**
     * Returns whether the bill owner has confirmed this share as paid (shown as "Paid").
     * The bill owner's own share, when above 0, is confirmed from the moment the bill is
     * created (BIL-35).
     *
     * @return {@code true} if Confirmed (Paid), {@code false} if Unconfirmed (Unpaid)
     */
    public boolean isConfirmed() {
        return isConfirmed;
    }

    /**
     * Returns when payment of this share was confirmed.
     *
     * @return the confirmation time, or an empty {@code Optional} if the share is not confirmed
     */
    public Optional<Instant> getConfirmedAt() {
        return Optional.ofNullable(confirmedAt);
    }

    /**
     * Returns when payment of this share was confirmed, as a nullable value for callers that
     * cannot use {@code Optional} (for example when writing the value to storage).
     *
     * @return the confirmation time, or {@code null} if the share is not confirmed
     */
    public Instant getConfirmedAtInstant() {
        return confirmedAt;
    }

    /**
     * Two shares are equal when all of their fields are equal.
     *
     * @param o the object to compare with
     * @return {@code true} if {@code o} is a {@code BillShare} with identical field values
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BillShare)) return false;
        BillShare billShare = (BillShare) o;
        return weightHundredths == billShare.weightHundredths &&
                shareCents == billShare.shareCents &&
                isConfirmed == billShare.isConfirmed &&
                Objects.equals(memberName, billShare.memberName) &&
                Objects.equals(confirmedAt, billShare.confirmedAt);
    }

    /**
     * Returns a hash code consistent with {@link #equals(Object)}.
     *
     * @return the hash code built from all fields
     */
    @Override
    public int hashCode() {
        return Objects.hash(memberName, weightHundredths, shareCents, isConfirmed, confirmedAt);
    }

    /**
     * Returns a readable description of this share, intended for logs and test failure messages.
     *
     * @return a string listing every field
     */
    @Override
    public String toString() {
        return "BillShare{" +
                "memberName='" + memberName + '\'' +
                ", weightHundredths=" + weightHundredths +
                ", shareCents=" + shareCents +
                ", isConfirmed=" + isConfirmed +
                ", confirmedAt=" + confirmedAt +
                '}';
    }
}