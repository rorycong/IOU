package splitter.shared;

import java.util.Objects;

/**
 * Calculated outstanding amounts for one member: owes and is owed.
 *
 * <p>This is message data produced by {@link OutstandingCalculator}. Both amounts are in
 * integer cents (GEN-9) and are never stored (OUT-6). Instances are immutable.
 */
public final class OutstandingAmounts {
    private final String memberName;
    private final long owesCents;
    private final long isOwedCents;

    /**
     * Creates the amounts for one member.
     *
     * @param memberName the member's name in the group; not null
     * @param owesCents  what the member owes others, in cents
     * @param isOwedCents what others owe the member, in cents
     * @throws NullPointerException if {@code memberName} is null
     */
    public OutstandingAmounts(String memberName, long owesCents, long isOwedCents) {
        this.memberName = Objects.requireNonNull(memberName, "memberName cannot be null");
        this.owesCents = owesCents;
        this.isOwedCents = isOwedCents;
    }

    /**
     * Returns the member these amounts belong to.
     *
     * @return the member's name in the group; never null
     */
    public String getMemberName() {
        return memberName;
    }

    /**
     * Returns what the member owes: the sum of the member's Unpaid shares in bills owned by
     * other members (OUT-3).
     *
     * @return the amount in cents
     */
    public long getOwesCents() {
        return owesCents;
    }

    /**
     * Returns what the member is owed: the sum of all Unpaid shares, belonging to other
     * members, in bills this member owns (OUT-4).
     *
     * @return the amount in cents
     */
    public long getIsOwedCents() {
        return isOwedCents;
    }

    /**
     * Two sets of amounts are equal when the member name and both amounts are equal.
     *
     * @param o the object to compare with
     * @return {@code true} if {@code o} is an {@code OutstandingAmounts} with the same values
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OutstandingAmounts)) return false;
        OutstandingAmounts that = (OutstandingAmounts) o;
        return owesCents == that.owesCents &&
                isOwedCents == that.isOwedCents &&
                Objects.equals(memberName, that.memberName);
    }

    /**
     * Returns a hash code consistent with {@link #equals(Object)}.
     *
     * @return the hash code built from all fields
     */
    @Override
    public int hashCode() {
        return Objects.hash(memberName, owesCents, isOwedCents);
    }

    /**
     * Returns a readable description, intended for logs and test failure messages.
     *
     * @return a string listing every field
     */
    @Override
    public String toString() {
        return "OutstandingAmounts{" +
                "memberName='" + memberName + '\'' +
                ", owesCents=" + owesCents +
                ", isOwedCents=" + isOwedCents +
                '}';
    }
}
