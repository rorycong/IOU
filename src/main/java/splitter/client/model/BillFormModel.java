package splitter.client.model;

import splitter.shared.Formatting;
import splitter.shared.InputValidator;
import splitter.shared.Member;
import splitter.shared.NewBill;
import splitter.shared.Result;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * manages the state, validation, and bill construction for the Create Bill form
 */
public class BillFormModel {
    private final GroupModel group;
    private final ConnectionModel connection;

    private String description = "";
    private String amountText = "";
    private final Map<String, String> weightTexts = new LinkedHashMap<>();
    private String dateText = "";

    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    /**
     * constructs a new BillFormModel observing the specified group and connection models
     *
     * @param group the GroupModel to observe for current members
     * @param connection the ConnectionModel to observe for server connectivity
     * @throws IllegalArgumentException if group or connection is null
     */
    public BillFormModel(GroupModel group, ConnectionModel connection) {
        if (group == null) {
            throw new IllegalArgumentException("group cannot be null");
        }
        if (connection == null) {
            throw new IllegalArgumentException("connection cannot be null");
        }
        this.group = group;
        this.connection = connection;

        this.group.addListener(this::syncWithGroupMembers);
        this.connection.addListener(this::notifyListeners);
    }

    /**
     * registers a listener to be notified when form inputs or validity states change
     *
     * @param listener the callback to invoke upon changes
     * @throws IllegalArgumentException if listener is null
     */
    public void addListener(Runnable listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener cannot be null");
        }
        listeners.add(listener);
    }

    /**
     * removes a registered listener
     *
     * @param listener the callback to remove
     * @throws IllegalArgumentException if listener is null
     */
    public void removeListener(Runnable listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener cannot be null");
        }
        listeners.remove(listener);
    }

    /**
     * notifies all registered listeners that form state has changed
     */
    private void notifyListeners() {
        for (Runnable r : listeners) {
            try {
                r.run();
            } catch (Exception ignored) {}
        }
    }

    /**
     * synchronizes the member weights map with the current members of the active group
     */
    private void syncWithGroupMembers() {
        List<Member> members = group.getCurrentMembers();
        for (Member m : members) {
            weightTexts.putIfAbsent(m.getName(), "0.00");
        }
        notifyListeners();
    }

    /**
     * sets the bill description input text and notifies listeners
     *
     * @param text the description entered by the user
     */
    public synchronized void setDescription(String text) {
        this.description = text != null ? text : "";
        notifyListeners();
    }

    /**
     * returns the current bill description input text
     *
     * @return the description text
     */
    public synchronized String getDescription() {
        return description;
    }

    /**
     * sets the total amount text and notifies listeners
     *
     * @param text the dollar amount string entered by the user
     */
    public synchronized void setAmountText(String text) {
        this.amountText = text != null ? text : "";
        notifyListeners();
    }

    /**
     * returns the current total amount input text
     *
     * @return the amount text
     */
    public synchronized String getAmountText() {
        return amountText;
    }

    /**
     * sets the weight text for a specified member and notifies listeners
     *
     * @param memberName the name of the member
     * @param text the weight value entered
     * @throws IllegalArgumentException if memberName is null
     */
    public synchronized void setWeightText(String memberName, String text) {
        if (memberName == null) {
            throw new IllegalArgumentException("memberName cannot be null");
        }
        weightTexts.put(memberName, text != null ? text : "");
        notifyListeners();
    }

    /**
     * returns the current weight text for the specified member
     *
     * @param memberName the name of the member
     * @return the weight text or empty string if not found
     */
    public synchronized String getWeightText(String memberName) {
        return weightTexts.getOrDefault(memberName, "");
    }

    /**
     * sets the suggested payback date text and notifies listeners
     *
     * @param text the date string in yyyy-mm-dd format
     */
    public synchronized void setDateText(String text) {
        this.dateText = text != null ? text : "";
        notifyListeners();
    }

    /**
     * returns the suggested payback date text
     *
     * @return the date text
     */
    public synchronized String getDateText() {
        return dateText;
    }

    /**
     * splits weights equally among current members per specification rules
     */
    public synchronized void applyEqualSplit() {
        List<String> names = getWeightRowNames();
        Map<String, Integer> equal = InputValidator.equalWeights(names);
        for (Map.Entry<String, Integer> entry : equal.entrySet()) {
            weightTexts.put(entry.getKey(), Formatting.formatWeight(entry.getValue()));
        }
        notifyListeners();
    }

    /**
     * returns the ordered list of member names corresponding to weight input rows
     *
     * @return list of member names in member list order
     */
    public synchronized List<String> getWeightRowNames() {
        List<Member> current = group.getCurrentMembers();
        List<String> names = new ArrayList<>();
        for (Member m : current) {
            names.add(m.getName());
        }
        return names;
    }

    /**
     * returns true if the weight for the specified member fails validation
     *
     * @param memberName the name of the member
     * @return true if weight input has an error, false otherwise
     */
    public synchronized boolean hasWeightError(String memberName) {
        String w = weightTexts.get(memberName);
        if (w == null) return true;
        return !InputValidator.parseWeightHundredths(w).isSuccess();
    }

    /**
     * returns the sum of all entered weights in hundredths, or -1 if any weight is invalid
     *
     * @return sum in hundredths, or -1 on error
     */
    public synchronized int getWeightSumHundredths() {
        List<String> names = getWeightRowNames();
        int sum = 0;
        for (String name : names) {
            String wt = weightTexts.get(name);
            Result<Integer> res = InputValidator.parseWeightHundredths(wt);
            if (!res.isSuccess()) {
                return -1;
            }
            sum += res.getData();
        }
        return sum;
    }

    /**
     * returns true if all form fields pass validation and the Create Bill button should be enabled
     *
     * @return true if bill is ready for submission, false otherwise
     */
    public synchronized boolean isSubmitEnabled() {
        if (!connection.isConnected()) {
            return false;
        }
        if (!InputValidator.validateName(description, "Description").isSuccess()) {
            return false;
        }
        Result<Long> amountRes = InputValidator.parseAmountCents(amountText);
        if (!amountRes.isSuccess() || amountRes.getData() <= 0) {
            return false;
        }
        Result<LocalDate> dateRes = InputValidator.parseOptionalDate(dateText);
        if (!dateRes.isSuccess()) {
            return false;
        }
        if (dateRes.getData() != null && dateRes.getData().isBefore(LocalDate.now())) {
            return false;
        }
        List<String> names = getWeightRowNames();
        if (names.isEmpty()) {
            return false;
        }
        for (String name : names) {
            if (hasWeightError(name)) {
                return false;
            }
        }
        return getWeightSumHundredths() == 100;
    }

    /**
     * constructs a NewBill instance from current valid form values, or Optional.empty() if invalid
     *
     * @return Optional containing the validated NewBill
     */
    public synchronized Optional<NewBill> buildNewBill() {
        if (!isSubmitEnabled()) {
            return Optional.empty();
        }
        String validDesc = InputValidator.validateName(description, "Description").getData();
        long totalCents = InputValidator.parseAmountCents(amountText).getData();
        LocalDate date = InputValidator.parseOptionalDate(dateText).getData();

        Map<String, Integer> weights = new LinkedHashMap<>();
        for (String name : getWeightRowNames()) {
            weights.put(name, InputValidator.parseWeightHundredths(weightTexts.get(name)).getData());
        }
        return Optional.of(new NewBill(validDesc, totalCents, weights, date));
    }

    /**
     * clears all input fields in the bill form and resets weights to 0.00
     */
    public synchronized void clear() {
        this.description = "";
        this.amountText = "";
        this.dateText = "";
        this.weightTexts.clear();
        syncWithGroupMembers();
        notifyListeners();
    }
}
