package splitter.client.controller;

import splitter.client.model.SessionModel;
import splitter.client.view.ErrorMessageView;
import splitter.shared.Credentials;
import splitter.shared.InputValidator;
import splitter.shared.Result;

import java.util.Objects;

/**
 * handles user actions on the Create Username screen and manages user registration
 */
public class UsernameController {
    private final ServerConnection server;
    private final SessionModel session;
    private final AppController app;
    private final ErrorMessageView errors;

    /**
     * constructs a UsernameController with required server, session, app, and error views
     *
     * @param server the server connection client
     * @param session the local session model
     * @param app the main application coordinator
     * @param errors the error view to display validation messages
     * @throws IllegalArgumentException if any argument is null
     */
    public UsernameController(ServerConnection server, SessionModel session, AppController app, ErrorMessageView errors) {
        if (server == null || session == null || app == null || errors == null) {
            throw new IllegalArgumentException("arguments cannot be null");
        }
        this.server = server;
        this.session = session;
        this.app = app;
        this.errors = errors;
    }

    /**
     * processes a request to create a new user account with the specified username and server address
     *
     * @param username the username to validate and register
     * @param serverAddress the backend server address to connect to
     */
    public void createUsernameRequested(String username, String serverAddress) {
        Result<String> validation = InputValidator.validateUsername(username);
        if (!validation.isSuccess()) {
            errors.show(validation.getFailureReason());
            return;
        }

        Result<Credentials> result = server.createUser(validation.getData(), serverAddress);
        if (result.isSuccess()) {
            Credentials creds = result.getData();
            if (serverAddress != null && !serverAddress.isBlank()) {
                session.setServerAddress(serverAddress.trim());
            }
            session.saveIdentity(creds.getUsername(), creds.getLoginToken());
            app.showHomeScreen();
        } else {
            errors.show(result.getFailureReason());
        }
    }
}
