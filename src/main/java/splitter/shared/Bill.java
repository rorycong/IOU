package splitter.shared;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A bill and the shares fixed when it was created.
 *
 * <p>This is message data used by both the client and the server. The server's
 * {@code BillApiController} creates it, the repositories store and load it, and the browser
 * displays it. Instances are immutable: confirming a payment or changing the date is stored by
 * the repository and arrives on the client as a new {@code Bill} on the next refresh.
 *
 * <p>The shares are stored with the bill, so later changes to the group's member list do not
 * change them (SPL-8). Money is in integer cents (GEN-9).
 *
 * <p>The bill owner is identified by name, username and member order. The member order is the
 * most reliable of the three. A bill built with the older constructors has no username (null)
 * and a member order of -1; the methods below then fall back to comparing names.
 */
public final class Bill {
    private final long id;
    private final String description;
    private final long totalCents;
    private final String billOwnerMemberName;
    private final String billOwnerUsername;
    private final int billOwnerMemberOrder;
    private final Instant createdAt;
    private final LocalDate suggestedDate;
    private final List<BillShare> shares;

    /**
     * Creates a bill without an owner username or member order. Kept for older fixtures and
     * local records; the username is null and the member order is -1.
     *
     * @param id                  the bill's id (0 for a bill that has not been stored yet)
     * @param description         what the bill is for, with surrounding whitespace removed; not null
     * @param totalCents          the total amount in cents
     * @param billOwnerMemberName the bill owner's name in this group; not null
     * @param createdAt           when the bill was created; not null
     * @param suggestedDate       the suggested pay-back date, or {@code null} for none
     * @param shares              one share per member who was current at creation
     * @throws NullPointerException if {@code description}, {@code billOwnerMemberName},
     *                              {@code createdAt} or {@code shares} is null
     */
    public Bill(long id, String description, long totalCents, String billOwnerMemberName,
                Instant createdAt, LocalDate suggestedDate, List<BillShare> shares) {
        this(id, description, totalCents, billOwnerMemberName, null, -1,
                createdAt, suggestedDate, shares);
    }

    /**
     * Creates a bill with an owner username but no member order (the order is set to -1).
     * Kept for older fixtures and local records.
     *
     * @param id                  the bill's id (0 for a bill that has not been stored yet)
     * @param description         what the bill is for, with surrounding whitespace removed; not null
     * @param totalCents          the total amount in cents
     * @param billOwnerMemberName the bill owner's name in this group; not null
     * @param billOwnerUsername   the bill owner's username, or {@code null} if unknown
     * @param createdAt           when the bill was created; not null
     * @param suggestedDate       the suggested pay-back date, or {@code null} for none
     * @param shares              one share per member who was current at creation
     * @throws NullPointerException if {@code description}, {@code billOwnerMemberName},
     *                              {@code createdAt} or {@code shares} is null
     */
    public Bill(long id, String description, long totalCents, String billOwnerMemberName,
                String billOwnerUsername, Instant createdAt, LocalDate suggestedDate, List<BillShare> shares) {
        this(id, description, totalCents, billOwnerMemberName, billOwnerUsername, -1,
                createdAt, suggestedDate, shares);
    }

    /**
     * Creates a bill. This is the full constructor that the other two use.
     *
     * <p>The share list is copied, so later changes to the list passed in do not affect this
     * bill.
     *
     * @param id                   the bill's id; the server assigns the real id when the bill is
     *                             stored, so a bill that has not been stored yet uses 0
     * @param description          what the bill is for, with surrounding whitespace removed; not null
     * @param totalCents           the total amount in cents
     * @param billOwnerMemberName  the bill owner's name in this group; not null
     * @param billOwnerUsername    the bill owner's username, or {@code null} if unknown
     * @param billOwnerMemberOrder the bill owner's position in member list order, which
     *                             identifies the owner's membership; -1 if unknown
     * @param createdAt            when the bill was created; not null
     * @param suggestedDate        the suggested pay-back date, or {@code null} for none
     * @param shares               one share per member who was current at creation, in member
     *                             list order
     * @throws NullPointerException if {@code description}, {@code billOwnerMemberName},
     *                              {@code createdAt} or {@code shares} is null
     */
    public Bill(long id, String description, long totalCents, String billOwnerMemberName,
                String billOwnerUsername, int billOwnerMemberOrder, Instant createdAt,
                LocalDate suggestedDate, List<BillShare> shares) {
        this.id = id;
        this.description = Objects.requireNonNull(description, "description cannot be null");
        this.totalCents = totalCents;
        this.billOwnerMemberName = Objects.requireNonNull(billOwnerMemberName, "billOwnerMemberName cannot be null");
        this.billOwnerUsername = billOwnerUsername;
        this.billOwnerMemberOrder = billOwnerMemberOrder;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt cannot be null");
        this.suggestedDate = suggestedDate;
        this.shares = Collections.unmodifiableList(new ArrayList<>(shares));
    }

    /**
     * Returns the bill's id.
     *
     * @return the id assigned by the server when the bill was stored
     */
    public long getId() { return id; }

    /**
     * Returns what the bill is for.
     *
     * @return the description with leading and trailing whitespace removed (BIL-34)
     */
    public String getDescription() { return description; }

    /**
     * Returns the total amount of the bill.
     *
     * @return the total in cents
     */
    public long getTotalCents() { return totalCents; }

    /**
     * Returns the name of the bill owner, the member who created the bill and who confirms when
     * other members have paid. The owner may since have left the group.
     *
     * @return the bill owner's name in this group; never null
     */
    public String getBillOwnerMemberName() { return billOwnerMemberName; }

    /**
     * Returns the username of the bill owner. Usernames are kept on the server and are not sent
     * to other members.
     *
     * @return the bill owner's username, or {@code null} if unknown
     */
    public String getBillOwnerUsername() { return billOwnerUsername; }

    /**
     * Returns the position of the bill owner in member list order, which identifies the
     * owner's membership.
     *
     * @return the bill owner's member order, or -1 if unknown
     */
    public int getBillOwnerMemberOrder() { return billOwnerMemberOrder; }

    /**
     * Returns when the server recorded the bill. Bills are listed newest first by this time.
     *
     * @return the creation time; never null
     */
    public Instant getCreatedAt() { return createdAt; }

    /**
     * Returns the suggested pay-back date. The date is advisory only (DAT-10).
     *
     * @return the date, or an empty {@code Optional} if the bill has none
     */
    public Optional<LocalDate> getSuggestedDate() { return Optional.ofNullable(suggestedDate); }

    /**
     * Returns the suggested pay-back date as a nullable value, for callers that cannot use
     * {@code Optional} (for example when writing the value to storage).
     *
     * @return the date, or {@code null} if the bill has none
     */
    public LocalDate getSuggestedDateValue() { return suggestedDate; }

    /**
     * Returns every share of the bill, including shares of 0 cents.
     *
     * @return an unmodifiable list of shares in member list order
     */
    public List<BillShare> getShares() { return shares; }

    /**
     * Finds one member's share by name. Names are compared ignoring letter case, the same rule
     * used for member names everywhere else.
     *
     * @param memberName the member's name in this group
     * @return the member's share, or an empty {@code Optional} if the bill has no share under
     *         that name
     */
    public Optional<BillShare> findShare(String memberName) {
        return shares.stream().filter(s -> InputValidator.namesEqual(s.getMemberName(), memberName)).findFirst();
    }

    /**
     * Finds one member's share by member order, which identifies the membership exactly. This
     * is the safer lookup when the order is known.
     *
     * @param memberOrder the member's position in member list order
     * @return the member's share, or an empty {@code Optional} if the bill has no share for
     *         that member
     */
    public Optional<BillShare> findShare(int memberOrder) {
        return shares.stream().filter(s -> s.getMemberOrder() == memberOrder).findFirst();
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
        return shares.stream().noneMatch(s -> s.getShareCents() > 0 && !s.isConfirmed());
    }

    /**
     * Counts the confirmed shares that other members owe the bill owner. This is the "n" in the
     * "n of m paid" text (BLD-3). The bill owner's own share and shares of 0 cents are left out.
     *
     * @return the number of confirmed shares above 0 cents that belong to members other than
     *         the bill owner
     * @see #getPayableSharesCount()
     */
    public int getPaidSharesCount() {
        return (int) shares.stream().filter(this::isOwedShare)
                .filter(BillShare::isConfirmed).count();
    }

    /**
     * Counts the shares that other members owe the bill owner, whether paid or not. This is the
     * "m" in the "n of m paid" text (BLD-3). The bill owner's own share and shares of 0 cents
     * are left out.
     *
     * @return the number of shares above 0 cents that belong to members other than the bill
     *         owner
     * @see #getPaidSharesCount()
     */
    public int getPayableSharesCount() {
        return (int) shares.stream().filter(this::isOwedShare).count();
    }

    /**
     * Decides whether a share is money owed to the bill owner by someone else: it must be above
     * 0 cents and must not be the bill owner's own share. When both the owner's and the share's
     * member order are known they are compared; otherwise the names are compared ignoring case.
     */
    private boolean isOwedShare(BillShare share) {
        if (share.getShareCents() <= 0) return false;
        if (billOwnerMemberOrder >= 0 && share.getMemberOrder() >= 0) {
            return share.getMemberOrder() != billOwnerMemberOrder;
        }
        return !InputValidator.namesEqual(share.getMemberName(), billOwnerMemberName);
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
        if (!(o instanceof Bill that)) return false;
        return id == that.id && totalCents == that.totalCents
                && billOwnerMemberOrder == that.billOwnerMemberOrder
                && Objects.equals(description, that.description)
                && Objects.equals(billOwnerMemberName, that.billOwnerMemberName)
                && Objects.equals(billOwnerUsername, that.billOwnerUsername)
                && Objects.equals(createdAt, that.createdAt)
                && Objects.equals(suggestedDate, that.suggestedDate)
                && Objects.equals(shares, that.shares);
    }

    /**
     * Returns a hash code consistent with {@link #equals(Object)}.
     *
     * @return the hash code built from all fields
     */
    @Override
    public int hashCode() {
        return Objects.hash(id, description, totalCents, billOwnerMemberName, billOwnerUsername,
                billOwnerMemberOrder, createdAt, suggestedDate, shares);
    }
}
