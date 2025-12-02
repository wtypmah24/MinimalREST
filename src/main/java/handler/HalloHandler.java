package handler;

import server.HttpRequest;
import server.HttpResponse;

import java.util.Map;

public class HalloHandler implements Handler {

    @Override
    public HttpResponse handle(HttpRequest request) {
        String body = "Hello from server!";
        Map<String, String> headers = Map.of(
                "Content-Type", "text/plain",
                "Content-Length", String.valueOf(body.length()));
        return new HttpResponse(200, "OK", headers, body);
    }
}
