package handler;

import server.HttpRequest;
import server.HttpResponse;

public interface Handler {
    HttpResponse handle(HttpRequest request) throws Exception;
}
