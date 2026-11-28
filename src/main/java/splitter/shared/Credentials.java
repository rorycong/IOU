package splitter.shared;

import java.util.Objects;

/**
 * represents user authentication credentials consisting of a username and a secret login session token
 */
public final class Credentials {
    private final String username;
    private final String loginToken;

    /**
     * constructs a credentials instance with the specified username and login token
     *
     * @param username the user account identifier
     * @param loginToken the cryptographic session bearer token
     * @throws NullPointerException if username or loginToken is null
     */
    public Credentials(String username, String loginToken) {
        this.username = Objects.requireNonNull(username, "username cannot be null");
        this.loginToken = Objects.requireNonNull(loginToken, "loginToken cannot be null");
    }

    /**
     * returns the account username
     *
     * @return the username string
     */
    public String getUsername() {
        return username;
    }

    /**
     * returns the secret login session token
     *
     * @return the login token string
     */
    public String getLoginToken() {
        return loginToken;
    }

    /**
     * indicates whether some other object is equal to this credentials instance
     *
     * @param o the reference object with which to compare
     * @return true if this object is equal to the argument, false otherwise
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Credentials)) return false;
        Credentials that = (Credentials) o;
        return Objects.equals(username, that.username) && Objects.equals(loginToken, that.loginToken);
    }

    /**
     * returns a hash code value for this credentials instance
     *
     * @return a hash code value for this object
     */
    @Override
    public int hashCode() {
        return Objects.hash(username, loginToken);
    }

    /**
     * returns a string representation of the credentials without exposing the secret token
     *
     * @return a string representation of this object
     */
    @Override
    public String toString() {
        return "Credentials{" + "username='" + username + '\'' + '}';
    }
}
