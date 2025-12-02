package utils;

import java.util.HashMap;
import java.util.Map;

public class JsonUtils {
    public static String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escape(entry.getKey())).append("\":");
            Object value = entry.getValue();
            if (value == null) {
                sb.append("null");
            } else if (value instanceof Number) {
                sb.append(value);
            } else {
                sb.append("\"").append(escape(value.toString())).append("\"");
            }
        }
        sb.append("}");
        return sb.toString();
    }

    public static Map<String, String> parseFlatStringValues(String json) {
        Map<String, String> result = new HashMap<>();
        if (json == null) return result;
        String s = json.trim();
        if (!s.startsWith("{") || !s.endsWith("}")) return result;
        s = s.substring(1, s.length() - 1).trim();
        if (s.isEmpty()) return result;

        // TODO: Check if ',' in a inner String
        String[] parts = s.split(",");
        for (String part : parts) {
            String[] kv = part.split(":", 2);
            if (kv.length != 2) continue;
            String key = stripQuotes(kv[0].trim());
            String val = kv[1].trim();
            if (val.startsWith("\"") && val.endsWith("\"")) {
                result.put(key, unescape(stripQuotes(val)));
            } else {
                result.put(key, val);
            }
        }
        return result;
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String unescape(String s) {
        return s.replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private static String stripQuotes(String s) {
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }
}
