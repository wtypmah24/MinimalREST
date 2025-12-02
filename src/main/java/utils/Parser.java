package utils;

import java.util.HashMap;
import java.util.Map;

public class Parser {
    public static Map<String, String> parseJsonBody(String body) {
        Map<String, String> map = new HashMap<>();
        body = body.trim();
        body = body.substring(1, body.length() - 1); // убираем {}
        for (String pair : body.split(",")) {
            String[] kv = pair.split(":");
            if (kv.length == 2) {
                String key = kv[0].trim().replaceAll("\"", "");
                String value = kv[1].trim().replaceAll("\"", "");
                map.put(key, value);
            }
        }
        return map;
    }
}
