package server;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;

public class HttpResponseWriter {
    public void writeResponse(OutputStream output, HttpResponse response) throws IOException {
        StringBuilder header = new StringBuilder();
        header.append("HTTP/1.1 ").append(response.statsCode()).append(" ").append(response.statusMessage()).append("\r\n");
        response.headers().forEach((k, v) -> header.append(k).append(": ").append(v).append("\r\n"));
        header.append("\r\n");

        output.write(header.toString().getBytes());
        output.write(response.body().getBytes());
        output.flush();
    }

    public void writeNotFound(OutputStream output) throws IOException {
        HttpResponse resp = new HttpResponse(
                404, "Not Found",
                Map.of("Content-Type", "text/plain", "Content-Length", "9"),
                "Not Found");
        writeResponse(output, resp);
    }
}
