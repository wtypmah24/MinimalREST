package middleware;

import annotations.MiddlewareComponent;
import annotations.Public;
import handler.Handler;
import jwt.JWTutil;
import server.HttpRequest;
import server.HttpResponse;
import utils.PropsUtils;

import java.util.Map;

@MiddlewareComponent()
public class JwtAuthMiddleware implements Middleware {

    private final String jwtSecret;

    public JwtAuthMiddleware() {
        this.jwtSecret = PropsUtils.get("jwt.secret", "defaultSecretKey");
    }

    @Override
    public HttpResponse apply(HttpRequest request, MiddlewareChain chain) {

        Handler handler = chain.getHandler();

        if (handler.getClass().isAnnotationPresent(Public.class)) {
            return chain.next(request);
        }

        try {
            String auth = request.getHeader("Authorization");
            if (auth == null || !auth.startsWith("Bearer ")) {
                return HttpResponse.unauthorized("Missing Authorization header");
            }

            String token = auth.substring("Bearer ".length());
            Map<String, String> claims =
                    JWTutil.verifyToken(token, jwtSecret);

            request.attributes().put("claims", claims);

            return chain.next(request);

        } catch (Exception e) {
            return HttpResponse.unauthorized("Invalid token");
        }
    }
}
