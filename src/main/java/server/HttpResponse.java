package server;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public record HttpResponse(int statsCode, String statusMessage, Map<String, String> headers, String body) {
    public static HttpResponse ok(String body) {
        return new HttpResponse(
                200,
                "OK",
                Map.of(
                        "Content-Type", "text/plain",
                        "Content-Length", String.valueOf(body.getBytes(StandardCharsets.UTF_8).length)),
                body
        );
    }

    public static HttpResponse notFound() {
        String body = "NOT FOUND";
        return new HttpResponse(
                404,
                "NOT FOUND",
                Map.of(
                        "Content-Type", "text/plain",
                        "Content-Length", String.valueOf(
                                body.getBytes(StandardCharsets.UTF_8).length
                        )
                ),
                body
        );
    }


    public static HttpResponse unauthorized(String message) {
        return new HttpResponse(
                401,
                "Unauthorized",
                Map.of(
                        "Content-Type", "text/plain",
                        "Content-Length", String.valueOf(message.getBytes(StandardCharsets.UTF_8).length)),
                message
        );
    }

    public static HttpResponse forbidden(String message) {
        return new HttpResponse(
                403,
                "Forbidden",
                Map.of(
                        "Content-Type", "text/plain",
                        "Content-Length", String.valueOf(message.getBytes(StandardCharsets.UTF_8).length)),
                message
        );
    }

    public static HttpResponse badRequest(String message) {
        return new HttpResponse(
                400,
                "Bad Request",
                Map.of(
                        "Content-Type", "text/plain",
                        "Content-Length", String.valueOf(message.getBytes(StandardCharsets.UTF_8).length)),
                message
        );
    }

    public static HttpResponse internalError(String message) {
        return new HttpResponse(
                500,
                "Internal Server Error",
                Map.of(
                        "Content-Type", "text/plain",
                        "Content-Length", String.valueOf(message.getBytes(StandardCharsets.UTF_8).length)),
                message
        );
    }

}
