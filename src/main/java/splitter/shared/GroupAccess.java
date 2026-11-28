package splitter.shared;

import java.util.Objects;

/**
 * represents an access authorization descriptor for group-level operations combining user credentials, group identifier, and group invite code
 */
public final class GroupAccess {
    private final Credentials credentials;
    private final long groupId;
    private final String groupCode;

    /**
     * constructs a group access descriptor with the specified credentials, group id, and group code
     *
     * @param credentials the user credentials executing the action
     * @param groupId the unique numerical identifier of the target group
     * @param groupCode the 6-character group invite code supplied for access verification
     * @throws NullPointerException if credentials is null
     */
    public GroupAccess(Credentials credentials, long groupId, String groupCode) {
        this.credentials = Objects.requireNonNull(credentials, "credentials cannot be null");
        this.groupId = groupId;
        this.groupCode = groupCode != null ? groupCode.trim() : "";
    }

    /**
     * returns the user credentials associated with this access descriptor
     *
     * @return the credentials instance
     */
    public Credentials getCredentials() {
        return credentials;
    }

    /**
     * returns the unique numerical identifier of the target group
     *
     * @return the group id
     */
    public long getGroupId() {
        return groupId;
    }

    /**
     * returns the group invite code supplied for verification
     *
     * @return the group code string
     */
    public String getGroupCode() {
        return groupCode;
    }

    /**
     * indicates whether some other object is equal to this group access descriptor
     *
     * @param o the reference object with which to compare
     * @return true if this object is equal to the argument, false otherwise
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GroupAccess)) return false;
        GroupAccess that = (GroupAccess) o;
        return groupId == that.groupId &&
                Objects.equals(credentials, that.credentials) &&
                Objects.equals(groupCode, that.groupCode);
    }

    /**
     * returns a hash code value for this group access descriptor
     *
     * @return a hash code value for this object
     */
    @Override
    public int hashCode() {
        return Objects.hash(credentials, groupId, groupCode);
    }
}
