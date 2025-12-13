package middleware;

import server.HttpRequest;
import server.HttpResponse;

public interface Middleware {
    HttpResponse apply(HttpRequest request, MiddlewareChain chain);
}
