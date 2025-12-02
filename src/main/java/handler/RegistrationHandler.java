package handler;

import security.MyPasswordEncoder;
import server.HttpResponse;

import java.util.Map;

public class RegistrationHandler extends AuthHandler {
    private final MyPasswordEncoder encoder;
    private final Map<String, String> userPasswords;
    private final Map<String, String> userRoles;

    public RegistrationHandler(MyPasswordEncoder encoder, Map<String, String> userPasswords, Map<String, String> userRoles) {
        this.encoder = encoder;
        this.userPasswords = userPasswords;
        this.userRoles = userRoles;
    }

    @Override
    protected HttpResponse process(String login, String password) throws Exception {
        if (userPasswords.containsKey(login)) {
            return error(409, "Conflict", "User already exists");
        }

        String hash = encoder.hashPassword(password);
        userPasswords.put(login, hash);

        if (userPasswords.containsKey(login)) {
            return error(409, "Conflict", "User already exists");
        }

        try {
            hash = encoder.hashPassword(password);
        } catch (Exception e) {
            return error(500, "Internal Server Error", "Password hashing error");
        }

        userPasswords.put(login, hash);
        userRoles.put(login, "USER");

        return new HttpResponse(201, "Created", Map.of("Content-Type", "text/plain"), "User registered");
    }
}
