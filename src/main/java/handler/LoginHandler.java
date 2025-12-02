package handler;

import jwt.JWTutil;
import security.MyPasswordEncoder;
import server.HttpResponse;
import utils.JsonUtils;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class LoginHandler extends AuthHandler {
    private final MyPasswordEncoder encoder;
    private final Map<String, String> userPasswords;
    private final Map<String, String> userRoles;
    private final String jwtSecret;
    private final long jwtTtlSeconds;

    public LoginHandler(MyPasswordEncoder encoder, Map<String, String> userPasswords, Map<String, String> userRoles, String jwtSecret, long jwtTtlSeconds) {
        this.encoder = encoder;
        this.userPasswords = userPasswords;
        this.userRoles = userRoles;
        this.jwtSecret = jwtSecret;
        this.jwtTtlSeconds = jwtTtlSeconds;
    }

    @Override
    protected HttpResponse process(String login, String password) throws Exception {
        String storedHash = userPasswords.get(login);
        if (storedHash == null) {
            return error(401, "Unauthorized", "User not found");
        }

        boolean valid;
        try {
            valid = encoder.verifyPassword(password, storedHash);
        } catch (Exception e) {
            return error(500, "Internal Server Error", "Password verification error");
        }

        if (!valid) {
            return error(403, "Forbidden", "Invalid password");
        }

        String role = userRoles.getOrDefault(login, "USER");

        long exp = Instant.now().getEpochSecond() + jwtTtlSeconds;
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("login", login);
        payload.put("role", role);
        payload.put("exp", exp);

        String token;
        try {
            token = JWTutil.createToken(payload, jwtSecret);
        } catch (Exception e) {
            return error(500, "Internal Server Error", "Token generation error");
        }

        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("Authorization", "Bearer " + token);

        String body = JsonUtils.toJson(Map.of("token", token));
        return new HttpResponse(200, "OK", headers, body);
    }
}