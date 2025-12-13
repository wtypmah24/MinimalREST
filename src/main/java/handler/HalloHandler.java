package handler;

import annotations.Route;
import server.HttpRequest;
import server.HttpResponse;

@Route(method = "GET", path = "/hello")
public class HalloHandler extends Handler {
    @Override
    public HttpResponse handle(HttpRequest request) {
        String body = "Hello from server!";
        return json(body);
    }
}
