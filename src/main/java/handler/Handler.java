package handler;

import server.HttpRequest;
import server.HttpResponse;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public abstract class Handler {

    public abstract HttpResponse handle(HttpRequest request);

    protected HttpResponse ok(String body) {
        return textResponse(200, "OK", body);
    }

    protected HttpResponse created(String body) {
        return jsonResponse(201, "Created", body);
    }

    protected HttpResponse json(String body) {
        return jsonResponse(200, "OK", body);
    }

    protected HttpResponse textResponse(int code, String status, String body) {
        return new HttpResponse(
                code,
                status,
                Map.of(
                        "Content-Type", "text/plain",
                        "Content-Length", String.valueOf(body.getBytes(StandardCharsets.UTF_8).length)
                ),
                body
        );
    }

    protected HttpResponse jsonResponse(int code, String status, String body) {
        return new HttpResponse(
                code,
                status,
                Map.of(
                        "Content-Type", "application/json",
                        "Content-Length", String.valueOf(body.getBytes(StandardCharsets.UTF_8).length)
                ),
                body
        );
    }


    protected HttpResponse error(int code, String status, String message) {
        return textResponse(code, status, message);
    }

    protected HttpResponse badRequest(String message) {
        return error(400, "Bad Request", message);
    }

    protected HttpResponse notFound(String message) {
        return error(404, "Not Found", message);
    }

    protected HttpResponse serverError(String message) {
        return error(500, "Internal Server Error", message);
    }

    private String stripQuotes(String s) {
        if (s.startsWith("\"") && s.endsWith("\"")) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    protected String getPathParam(HttpRequest request, int index) {
        String[] parts = request.path().split("/");
        if (index >= parts.length) return null;
        return parts[index];
    }

}
