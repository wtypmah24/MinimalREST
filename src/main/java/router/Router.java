package router;

import handler.Handler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Matcher;

public class Router {

    private static final Router INSTANCE = new Router();
    private final List<RouteDefinition> routes = new ArrayList<>();
    private static final Logger log =
            Logger.getLogger(Router.class.getName());


    public static Router getInstance() {
        return INSTANCE;
    }

    //TODO: Make universal
    public void addRoute(String method, String path, Handler handler) {
        routes.add(PathPatternParser.build(method, path, handler));
    }

    public RouteMatch match(String method, String path) {

        log.info(() -> "Routing request: " + method + " " + path);

        for (RouteDefinition route : routes) {

            if (!route.method().equalsIgnoreCase(method)) {
                log.finer(() -> "Method mismatch: expected "
                        + route.method() + ", got " + method);
                continue;
            }

            Matcher m = route.pattern().matcher(path);
            if (!m.matches()) {
                log.finer(() -> "Path mismatch: " + path
                        + " !~ " + route.pattern());
                continue;
            }

            Map<String, String> params = new HashMap<>();
            for (int i = 0; i < route.paramNames().size(); i++) {
                params.put(route.paramNames().get(i), m.group(i + 1));
            }

            log.info(() -> "Matched route: "
                    + route.method() + " "
                    + route.rawPath()
                    + " params=" + params);

            return new RouteMatch(route.handler(), params);
        }

        log.warning(() -> "No route found for " + method + " " + path);
        return null;
    }
}
