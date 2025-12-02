package jwt;

import server.HttpRequest;

import java.util.Map;

public class JwtAuthMiddleware {
    private final String jwtSecret;

    public JwtAuthMiddleware(String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public Map<String, String> requireAuth(HttpRequest request) throws Exception {
        String auth = request.headers().get("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Missing Authorization header");
        }
        String token = auth.substring("Bearer ".length());
        return JWTutil.verifyToken(token, jwtSecret);
    }
}
