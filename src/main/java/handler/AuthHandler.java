package handler;

import server.HttpRequest;
import server.HttpResponse;

import java.util.Map;

import static utils.Parser.parseJsonBody;

public abstract class AuthHandler implements Handler {

    @Override
    public final HttpResponse handle(HttpRequest request) {
        Map<String, String> params;

        try {
            params = parseCredentials(request.body());
        } catch (IllegalArgumentException e) {
            return error(400, "Bad Request", e.getMessage());
        } catch (Exception e) {
            return error(500, "Internal Server Error", "Failed to parse request body");
        }

        String login = params.get("login");
        String password = params.get("password");

        try {
            return process(login, password);
        } catch (Exception e) {
            return error(500, "Internal Server Error", "Internal auth error");
        }
    }

    protected abstract HttpResponse process(String login, String password) throws Exception;

    protected Map<String, String> parseCredentials(String body) {
        Map<String, String> params = parseJsonBody(body);

        String login = params.get("login");
        String password = params.get("password");

        if (login == null || password == null) {
            throw new IllegalArgumentException("Missing login or password");
        }

        return params;
    }

    protected HttpResponse error(int code, String status, String message) {
        return new HttpResponse(
                code, status,
                Map.of("Content-Type", "text/plain"),
                message
        );
    }
}

