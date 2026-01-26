package router;

import handler.Handler;

import java.util.List;
import java.util.regex.Pattern;

public record RouteDefinition(String method, String rawPath, Pattern pattern, List<String> paramNames,
                              Handler handler) {
}
