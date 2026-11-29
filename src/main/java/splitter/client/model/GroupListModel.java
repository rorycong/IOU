package splitter.client.model;

import splitter.shared.GroupSummary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * stores the list of groups of which the current user is an active member
 */
public class GroupListModel {
    private List<GroupSummary> groups = Collections.emptyList();
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    /**
     * constructs a new empty GroupListModel
     */
    public GroupListModel() {}

    /**
     * registers a listener to be notified when the list of groups changes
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
     * notifies all registered listeners that the group list has changed
     */
    private void notifyListeners() {
        for (Runnable r : listeners) {
            try {
                r.run();
            } catch (Exception ignored) {}
        }
    }

    /**
     * replaces the current list of groups with a new list, notifying listeners if changed
     *
     * @param newGroups the updated list of group summaries
     * @throws IllegalArgumentException if newGroups is null
     */
    public synchronized void replaceGroups(List<GroupSummary> newGroups) {
        if (newGroups == null) {
            throw new IllegalArgumentException("newGroups cannot be null");
        }
        List<GroupSummary> list = new ArrayList<>(newGroups);
        if (!Objects.equals(this.groups, list)) {
            this.groups = Collections.unmodifiableList(list);
            notifyListeners();
        }
    }

    /**
     * returns an unmodifiable list of group summaries currently stored
     *
     * @return unmodifiable list of groups
     */
    public synchronized List<GroupSummary> getGroups() {
        return groups;
    }
}
