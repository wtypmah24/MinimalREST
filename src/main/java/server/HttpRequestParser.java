package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class HttpRequestParser {
    public HttpRequest parse(BufferedReader input) throws IOException {

        String requestLine = input.readLine();
        System.out.println(requestLine);
        if (requestLine == null || requestLine.isEmpty()) {
            return null;
        }

        String[] parts = requestLine.split(" ");
        String method = parts[0];
        String path = parts[1];

        Map<String, String> headers = new HashMap<>();
        String line;
        while (!(line = input.readLine()).isEmpty()) {
            int colonPos = line.indexOf(':');
            if (colonPos != -1) {
                String key = line.substring(0, colonPos).trim();
                String value = line.substring(colonPos + 1).trim();
                headers.put(key, value);
            }
        }

        StringBuilder body = new StringBuilder();
        if (headers.containsKey("Content-Length")) {
            int contentLength = Integer.parseInt(headers.get("Content-Length"));
            for (int i = 0; i < contentLength; i++) {
                int c = input.read();
                if (c == -1) break;
                body.append((char) c);
            }
        }

        return new HttpRequest(method, path, headers, body.toString(), new HashMap<>());
    }
}
