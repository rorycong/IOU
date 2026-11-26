package splitter.server.controller;

import splitter.server.model.StorageException;
import splitter.server.model.TokenGenerator;
import splitter.server.model.UserRepository;
import splitter.shared.Credentials;
import splitter.shared.FailureReasons;
import splitter.shared.InputValidator;
import splitter.shared.Result;

import java.util.Objects;

/**
 * coordinates user registration and authentication token creation
 */
public class UserApiController {
    private final UserRepository users;
    private final TokenGenerator tokens;

    /**
     * constructs a user API controller with the specified user repository and token generator
     *
     * @param users the repository managing persistent user storage
     * @param tokens the generator creating secure authentication tokens
     * @throws NullPointerException if users or tokens is null
     */
    public UserApiController(UserRepository users, TokenGenerator tokens) {
        this.users = Objects.requireNonNull(users, "UserRepository cannot be null");
        this.tokens = Objects.requireNonNull(tokens, "TokenGenerator cannot be null");
    }

    /**
     * creates a new user account with the specified username and issues an initial login token
     *
     * @param username the desired username for the new account
     * @return a Result containing the user Credentials on success, or a failure message if validation fails, the username is taken, or storage fails
     */
    public Result<Credentials> createUser(String username) {
        try {
            Result<String> validation = InputValidator.validateUsername(username);
            if (!validation.isSuccess()) {
                return Result.fail(validation.getFailureReason());
            }
            String validUsername = validation.getData();

            if (users.usernameExists(validUsername)) {
                return Result.fail(FailureReasons.USERNAME_TAKEN);
            }

            String token = tokens.generateLoginToken();
            users.createUser(validUsername, token);
            return Result.ok(new Credentials(validUsername, token));
        } catch (StorageException e) {
            return Result.fail("Storage error: " + e.getMessage());
        } catch (Exception e) {
            return Result.fail("Unexpected error: " + e.getMessage());
        }
    }
}
