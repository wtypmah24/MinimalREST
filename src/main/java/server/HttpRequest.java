package server;

import java.util.Map;

public record HttpRequest(String method, String path, Map<String, String> headers, String body,
                          Map<String, Object> attributes) {
    public String getHeader(String name) {
        if (headers == null) return null;
        return headers.getOrDefault(name, null);
    }

    public Object getAttribute(String key) {
        return attributes.get(key);
    }

    public void setAttribute(String key, Object value) {
        attributes.put(key, value);
    }
}
