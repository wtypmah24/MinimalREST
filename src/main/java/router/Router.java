package router;

import handler.Handler;

import java.util.HashMap;
import java.util.Map;

public class Router {
    private record RouteKey(String method, String path) {

    }

    private static final Router INSTANCE = new Router();

    private Router() {
    }

    public static Router getInstance() {
        return INSTANCE;
    }


    private final Map<RouteKey, Handler> routes = new HashMap<>();

    public void addRoute(String method, String path, Handler handler) {
        routes.put(new RouteKey(method, path), handler);
    }

    public Handler getHandler(String method, String path) {
        return routes.get(new RouteKey(method, path));
    }
}
