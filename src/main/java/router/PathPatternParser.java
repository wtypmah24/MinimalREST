package router;

import handler.Handler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class PathPatternParser {

    public static RouteDefinition build(
            String method,
            String pathTemplate,
            Handler handler
    ) {

        List<String> paramNames = new ArrayList<>();

        String regex = Arrays.stream(pathTemplate.split("/"))
                .map(part -> {
                    if (part.startsWith("{") && part.endsWith("}")) {
                        String name = part.substring(1, part.length() - 1);
                        paramNames.add(name);
                        return "([^/]+)";
                    }
                    return Pattern.quote(part);
                })
                .collect(Collectors.joining("/"));

        Pattern pattern = Pattern.compile("^" + regex + "$");

        return new RouteDefinition(
                method,
                pathTemplate,
                pattern,
                paramNames,
                handler
        );
    }
}

