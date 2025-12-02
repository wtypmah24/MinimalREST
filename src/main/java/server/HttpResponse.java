package server;

import java.util.Map;

public record HttpResponse(int statsCode, String statusMessage, Map<String, String> headers, String body) {
}
