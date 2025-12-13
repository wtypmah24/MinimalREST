package handler;

import annotations.Component;
import annotations.Inject;
import annotations.Public;
import annotations.Route;
import dao.UserDao;
import jwt.JWTutil;
import security.MyPasswordEncoder;
import server.HttpRequest;
import server.HttpResponse;
import utils.JsonUtils;
import utils.PropsUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Public
@Component
@Route(method = "POST", path = "/login")
public class LoginUserHandler extends Handler {

    private final MyPasswordEncoder encoder;
    private final String jwtSecret = PropsUtils.get("jwt.secret", "defaultSecretKey");
    private final long jwtTtlSeconds = Long.parseLong(PropsUtils.get("jwt.ttlSeconds", "3600"));
    private final UserDao userDao;

    @Inject
    public LoginUserHandler(MyPasswordEncoder encoder, UserDao userDao) {
        this.encoder = encoder;
        this.userDao = userDao;
    }

    @Override
    public HttpResponse handle(HttpRequest request) {
        Map<String, String> loginPassword = parseBasicAuth(request);
        return process(loginPassword.get("login"), loginPassword.get("password"));
    }

    protected HttpResponse process(String login, String password) {

        String storedHash = loadPassword(login);
        if (storedHash == null) {
            return error(401, "Unauthorized", "User not found");
        }

        if (!verify(password, storedHash)) {
            return error(403, "Forbidden", "Invalid password");
        }

        String role = loadRole(login);
        String token = generateToken(login, role);
        return ok(JsonUtils.toJson(Map.of("token", token)));
    }


    protected Map<String, String> parseBasicAuth(HttpRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Basic ")) {
            throw new IllegalArgumentException("Missing Basic Authorization header");
        }

        String base64 = auth.substring("Basic ".length()).trim();

        String decoded;
        try {
            decoded = new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid Base64 in Authorization header");
        }

        int colonIndex = decoded.indexOf(':');
        if (colonIndex < 0) {
            throw new IllegalArgumentException("Invalid Basic Auth format");
        }

        String login = decoded.substring(0, colonIndex);
        String password = decoded.substring(colonIndex + 1);

        Map<String, String> params = new HashMap<>();
        params.put("login", login);
        params.put("password", password);
        return params;
    }

    private String loadPassword(String login) {
        try {
            return userDao.getPassByLogin(login);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load password", e);
        }
    }

    private String loadRole(String login) {
        try {
            return userDao.getRoleByLogin(login);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load role", e);
        }
    }

    private boolean verify(String password, String hash) {
        try {
            return encoder.verifyPassword(password, hash);
        } catch (Exception e) {
            throw new RuntimeException("Password verification failed", e);
        }
    }

    private String generateToken(String login, String role) {
        try {
            long exp = Instant.now().getEpochSecond() + jwtTtlSeconds;

            Map<String, Object> payload = Map.of(
                    "login", login,
                    "role", role,
                    "exp", exp
            );

            return JWTutil.createToken(payload, jwtSecret);
        } catch (Exception e) {
            throw new RuntimeException("Token generation failed", e);
        }
    }
}
