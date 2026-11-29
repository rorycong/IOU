package splitter.shared;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A bill submitted by a client before shares are calculated.
 *
 * <p>This is message data used by both the client and the server. The browser builds it from
 * the Create Bill form, and the server's {@code BillApiController} receives it, validates it
 * again (the server never trusts the client's checks), and passes the weights to the
 * {@code SplitCalculator} to produce shares. Instances are immutable.
 *
 * <p>Money is in integer cents and weights are in integer hundredths, never floating point
 * (GEN-9).
 */
public final class NewBill {
    private final String description;
    private final long totalCents;
    private final Map<String, Integer> weightsHundredths;
    private final LocalDate suggestedDate;

    /**
     * Creates a submitted bill.
     *
     * <p>The weights map is copied, so later changes to the map passed in do not affect this
     * bill. The copy keeps the iteration order of the map passed in. The server does not rely
     * on that order: it rebuilds the weights in member list order itself.
     *
     * @param description       what the bill is for; not null (it may still be rejected later,
     *                          for example if it is blank)
     * @param totalCents        the total amount in cents
     * @param weightsHundredths each member's weight in hundredths, keyed by the member's name in
     *                          the group; not null
     * @param suggestedDate     the suggested pay-back date, or {@code null} for none
     * @throws NullPointerException if {@code description} or {@code weightsHundredths} is null
     */
    public NewBill(String description, long totalCents, Map<String, Integer> weightsHundredths, LocalDate suggestedDate) {
        this.description = Objects.requireNonNull(description, "description cannot be null");
        this.totalCents = totalCents;
        this.weightsHundredths = Collections.unmodifiableMap(new LinkedHashMap<>(weightsHundredths));
        this.suggestedDate = suggestedDate;
    }

    /**
     * Returns the description exactly as submitted, before whitespace is stripped.
     *
     * @return the description; never null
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
     * Returns each member's weight, keyed by member name.
     *
     * @return an unmodifiable map of member name to weight in hundredths
     */
    public Map<String, Integer> getWeightsHundredths() {
        return weightsHundredths;
    }

    /**
     * Returns the suggested pay-back date.
     *
     * @return the date, or an empty {@code Optional} if none was given
     */
    public Optional<LocalDate> getSuggestedDate() {
        return Optional.ofNullable(suggestedDate);
    }

    /**
     * Returns the suggested pay-back date as a nullable value, for callers that cannot use
     * {@code Optional} (for example when writing the value to storage).
     *
     * @return the date, or {@code null} if none was given
     */
    public LocalDate getSuggestedDateValue() {
        return suggestedDate;
    }

    /**
     * Two new bills are equal when their description, total, weights and date are equal.
     *
     * @param o the object to compare with
     * @return {@code true} if {@code o} is a {@code NewBill} with identical field values
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NewBill)) return false;
        NewBill newBill = (NewBill) o;
        return totalCents == newBill.totalCents &&
                Objects.equals(description, newBill.description) &&
                Objects.equals(weightsHundredths, newBill.weightsHundredths) &&
                Objects.equals(suggestedDate, newBill.suggestedDate);
    }

    /**
     * Returns a hash code consistent with {@link #equals(Object)}.
     *
     * @return the hash code built from all fields
     */
    @Override
    public int hashCode() {
        return Objects.hash(description, totalCents, weightsHundredths, suggestedDate);
    }
}
