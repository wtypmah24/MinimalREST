package router;

import handler.Handler;

import java.util.Map;

public record RouteMatch(Handler handler, Map<String, String> pathParams) {
}

