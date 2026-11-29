package splitter.client.view;

import splitter.client.model.GroupModel;
import splitter.client.model.OutstandingModel;
import splitter.shared.Formatting;
import splitter.shared.InputValidator;
import splitter.shared.Member;
import splitter.shared.OutstandingAmounts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * displays the list of current group members with owner tags, 'you' indicator, and outstanding balances
 */
public class MemberListView {
    private final GroupModel group;
    private final OutstandingModel outstanding;

    /**
     * represents a rendered member entry row in the Members area
     */
    public static class MemberRow {
        public final String name;
        public final boolean isOwner;
        public final boolean isYou;
        public final String owesFormatted;
        public final String isOwedFormatted;

        /**
         * constructs a MemberRow with name, owner tag, you tag, and formatted dollar amounts
         *
         * @param name the member's display name
         * @param isOwner true if member has the owner designation
         * @param isYou true if member corresponds to the logged in user
         * @param owesFormatted formatted string of amount owed (e.g. "$12.50")
         * @param isOwedFormatted formatted string of amount is owed (e.g. "$0.00")
         */
        public MemberRow(String name, boolean isOwner, boolean isYou, String owesFormatted, String isOwedFormatted) {
            this.name = name;
            this.isOwner = isOwner;
            this.isYou = isYou;
            this.owesFormatted = owesFormatted;
            this.isOwedFormatted = isOwedFormatted;
        }
    }

    private final List<MemberRow> rows = new ArrayList<>();

    /**
     * constructs a MemberListView observing the group model and outstanding balances model
     *
     * @param group the GroupModel to observe
     * @param outstanding the OutstandingModel to observe
     * @throws IllegalArgumentException if group or outstanding is null
     */
    public MemberListView(GroupModel group, OutstandingModel outstanding) {
        if (group == null || outstanding == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.group = group;
        this.outstanding = outstanding;

        this.group.addListener(this::refresh);
        this.outstanding.addListener(this::refresh);
        refresh();
    }

    /**
     * recalculates and refreshes the displayed member rows and their formatted balances
     */
    public void refresh() {
        rows.clear();
        String currentMemberName = group.getSnapshot().map(s -> s.getCurrentMemberName()).orElse("");
        List<Member> members = group.getCurrentMembers();
        List<OutstandingAmounts> balances = outstanding.getOutstanding();

        for (int i = 0; i < members.size(); i++) {
            Member m = members.get(i);
            boolean isYou = InputValidator.namesEqual(m.getName(), currentMemberName);
            long owes = 0;
            long isOwed = 0;
            if (i < balances.size()) {
                owes = balances.get(i).getOwesCents();
                isOwed = balances.get(i).getIsOwedCents();
            }
            rows.add(new MemberRow(
                    m.getName(),
                    m.isOwner(),
                    isYou,
                    Formatting.formatCents(owes),
                    Formatting.formatCents(isOwed)
            ));
        }
    }

    /**
     * returns an unmodifiable list of rendered member rows
     *
     * @return unmodifiable list of MemberRow objects
     */
    public List<MemberRow> getRows() {
        return Collections.unmodifiableList(rows);
    }
}
