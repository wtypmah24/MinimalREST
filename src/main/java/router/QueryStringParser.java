package router;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class QueryStringParser {

    private QueryStringParser() {
    }

    public static Map<String, String> parse(String path) {
        Map<String, String> params = new HashMap<>();

        int idx = path.indexOf('?');
        if (idx < 0 || idx == path.length() - 1) {
            return params;
        }

        String query = path.substring(idx + 1);

        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String value = kv.length > 1
                    ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8)
                    : "";

            params.put(key, value);
        }

        return params;
    }
}

