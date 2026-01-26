package server;

import java.util.Map;

public record HttpRequest(
        String method,
        String path,
        Map<String, String> headers,
        String body,
        Map<String, Object> attributes
) {
    public String getHeader(String name) {
        return headers != null ? headers.get(name) : null;
    }

    public void setAttribute(String key, Object value) {
        attributes.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> pathParams() {
        return (Map<String, String>) attributes.getOrDefault("pathParams", Map.of());
    }

    public String getPathParam(String name) {
        return pathParams().get(name);
    }

    @SuppressWarnings("unchecked")
    public String getQueryParam(String name) {
        Map<String, String> qp =
                (Map<String, String>) attributes.get("queryParams");
        return qp != null ? qp.get(name) : null;
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> getQueryParams() {
        Map<String, String> qp =
                (Map<String, String>) attributes.get("queryParams");
        return qp != null ? qp : Map.of();
    }
}
