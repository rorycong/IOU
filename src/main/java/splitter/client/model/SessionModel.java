package splitter.client.model;

import splitter.shared.Credentials;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * stores and persists local client settings including username, login token, and saved group codes
 */
public class SessionModel {
    private final Path configFile;
    private String username;
    private String loginToken;
    private String serverAddress = "http://localhost:8080";
    private final Map<Long, String> groupCodes = new ConcurrentHashMap<>();
    private boolean configUnreadable = false;

    /**
     * constructs a new SessionModel bound to the specified local configuration file
     *
     * @param configFile the path to the local configuration file
     */
    public SessionModel(Path configFile) {
        this.configFile = configFile;
    }

    /**
     * loads user identity, server address, and saved group codes from the configuration file
     */
    public void load() {
        configUnreadable = false;
        username = null;
        loginToken = null;
        groupCodes.clear();

        if (configFile == null || !Files.exists(configFile)) {
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int idx = line.indexOf('=');
                if (idx < 0) {
                    configUnreadable = true;
                    username = null;
                    loginToken = null;
                    return;
                }
                String key = line.substring(0, idx).trim();
                String val = line.substring(idx + 1).trim();

                switch (key) {
                    case "username" -> this.username = val;
                    case "loginToken" -> this.loginToken = val;
                    case "serverAddress" -> this.serverAddress = val;
                    default -> {
                        if (key.startsWith("group.")) {
                            try {
                                long gid = Long.parseLong(key.substring(6));
                                groupCodes.put(gid, val);
                            } catch (NumberFormatException ignored) {}
                        }
                    }
                }
            }
        } catch (Exception e) {
            configUnreadable = true;
            username = null;
            loginToken = null;
        }
    }

    /**
     * writes current session settings atomically to the configuration file
     */
    private void persist() {
        if (configFile == null) return;
        try {
            Path parent = configFile.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            Path tmp = Files.createTempFile(parent != null ? parent : Path.of("."), "session", ".tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                if (username != null) writer.write("username=" + username + "\n");
                if (loginToken != null) writer.write("loginToken=" + loginToken + "\n");
                if (serverAddress != null) writer.write("serverAddress=" + serverAddress + "\n");
                for (Map.Entry<Long, String> entry : groupCodes.entrySet()) {
                    writer.write("group." + entry.getKey() + "=" + entry.getValue() + "\n");
                }
            }
            Files.move(tmp, configFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ignored) {}
    }

    /**
     * returns true if the configuration file was found but corrupted or unreadable
     *
     * @return true if corrupted/unreadable, false otherwise
     */
    public boolean wasConfigUnreadable() {
        return configUnreadable;
    }

    /**
     * returns true if a valid username and login token are loaded
     *
     * @return true if identity exists, false otherwise
     */
    public boolean hasIdentity() {
        return !configUnreadable && username != null && !username.isBlank() && loginToken != null && !loginToken.isBlank();
    }

    /**
     * returns the credentials object for the current session, or null if no identity exists
     *
     * @return Credentials object or null
     */
    public Credentials getCredentials() {
        if (!hasIdentity()) {
            return null;
        }
        return new Credentials(username, loginToken);
    }

    /**
     * returns the stored username of the current user
     *
     * @return the username or null
     */
    public String getUsername() {
        return username;
    }

    /**
     * stores the username and login token and persists them to the configuration file
     *
     * @param username the registered username
     * @param loginToken the authentication token
     * @throws IllegalArgumentException if username or loginToken is null
     */
    public void saveIdentity(String username, String loginToken) {
        if (username == null || loginToken == null) {
            throw new IllegalArgumentException("username and loginToken cannot be null");
        }
        this.username = username;
        this.loginToken = loginToken;
        this.configUnreadable = false;
        persist();
    }

    /**
     * returns the configured backend server address
     *
     * @return the server address
     */
    public String getServerAddress() {
        return serverAddress;
    }

    /**
     * updates the backend server address and persists the change
     *
     * @param serverAddress the server URL to connect to
     * @throws IllegalArgumentException if serverAddress is null
     */
    public void setServerAddress(String serverAddress) {
        if (serverAddress == null) {
            throw new IllegalArgumentException("serverAddress cannot be null");
        }
        this.serverAddress = serverAddress;
        persist();
    }

    /**
     * retrieves the saved group code for a given group, if present
     *
     * @param groupId the group ID
     * @return Optional containing the saved group code
     */
    public Optional<String> getSavedGroupCode(long groupId) {
        return Optional.ofNullable(groupCodes.get(groupId));
    }

    /**
     * saves a group code for the specified group and persists it locally
     *
     * @param groupId the group ID
     * @param groupCode the group code to store
     * @throws IllegalArgumentException if groupCode is null
     */
    public void saveGroupCode(long groupId, String groupCode) {
        if (groupCode == null) {
            throw new IllegalArgumentException("groupCode cannot be null");
        }
        groupCodes.put(groupId, groupCode);
        persist();
    }

    /**
     * removes the saved group code for the specified group and updates persistent storage
     *
     * @param groupId the group ID whose saved code should be deleted
     */
    public void forgetGroupCode(long groupId) {
        if (groupCodes.remove(groupId) != null) {
            persist();
        }
    }
}
