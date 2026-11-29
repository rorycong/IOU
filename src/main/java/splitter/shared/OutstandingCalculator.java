package splitter.shared;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calculates current members' balances from saved bill shares.
 *
 * <p>Nothing is stored: the amounts are worked out from the bills and their payment statuses
 * every time (OUT-6). A bill owner's own share is never counted (OUT-5). This is a utility
 * class and cannot be instantiated.
 */
public final class OutstandingCalculator {
    private OutstandingCalculator() { }

    /**
     * Works out what each current member owes and is owed.
     *
     * <p>Only Unpaid shares above 0 cents are counted, and only shares owed to someone other
     * than the share's own member. For each such share:
     * <ul>
     *   <li>the member who owes it has the amount added to their "owes" (OUT-3);</li>
     *   <li>the bill owner has the amount added to their "is owed" (OUT-4).</li>
     * </ul>
     * A former member's share still counts towards the bill owner's "is owed", but a former
     * member gets no entry in the result because only current members are listed.
     *
     * @param snapshot the group's current state: its members and bills; not null
     * @return one {@link OutstandingAmounts} per current member, in member list order
     * @throws ArithmeticException if a total overflows a {@code long}
     */
    public static List<OutstandingAmounts> calculate(GroupSnapshot snapshot) {
        List<Member> currentMembers = snapshot.getCurrentMembers();
        Map<Integer, Long> owes = new LinkedHashMap<>();
        Map<Integer, Long> isOwed = new LinkedHashMap<>();
        for (Member member : currentMembers) {
            owes.put(member.getMemberOrder(), 0L);
            isOwed.put(member.getMemberOrder(), 0L);
        }

        for (Bill bill : snapshot.getBills()) {
            for (BillShare share : bill.getShares()) {
                if (share.isConfirmed() || share.getShareCents() <= 0) continue;
                if (share.getMemberOrder() == bill.getBillOwnerMemberOrder()) continue;

                if (owes.containsKey(share.getMemberOrder())) {
                    owes.merge(share.getMemberOrder(), share.getShareCents(), Math::addExact);
                }
                if (isOwed.containsKey(bill.getBillOwnerMemberOrder())) {
                    isOwed.merge(bill.getBillOwnerMemberOrder(), share.getShareCents(), Math::addExact);
                }
            }
        }

        List<OutstandingAmounts> result = new ArrayList<>();
        for (Member member : currentMembers) {
            int order = member.getMemberOrder();
            result.add(new OutstandingAmounts(member.getName(), owes.get(order), isOwed.get(order)));
        }
        return result;
    }
}
