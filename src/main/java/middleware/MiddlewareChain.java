package middleware;

import handler.Handler;
import server.HttpRequest;
import server.HttpResponse;

import java.util.Iterator;
import java.util.List;

public class MiddlewareChain {
    private final Iterator<Middleware> iterator;
    private final Handler handler;

    public MiddlewareChain(List<Middleware> middlewares, Handler handler) {
        this.iterator = middlewares.iterator();
        this.handler = handler;
    }

    public Handler getHandler() {
        return handler;
    }

    public HttpResponse next(HttpRequest request) {
        if (iterator.hasNext()) {
            return iterator.next().apply(request, this);
        }
        return handler.handle(request);
    }
}
