package server;

import java.util.Map;

public record HttpRequest(String method, String path, Map<String, String> headers, String body) {
    public String getHeader(String name) {
        if (headers == null) return null;
        return headers.getOrDefault(name, null);
    }
}
