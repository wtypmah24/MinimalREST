package server;

import middleware.Middleware;
import middleware.MiddlewareChain;
import router.QueryStringParser;
import router.RouteMatch;
import router.Router;
import utils.PropsUtils;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Server implements HttpServer {
    private final Router router;
    private final ExecutorService pool;
    private final int port = Integer.parseInt(PropsUtils.get("port", String.valueOf(8080)));
    private final HttpRequestParser parser;
    private final HttpResponseWriter responseWriter;
    private static final Logger log =
            Logger.getLogger(Server.class.getName());
    private volatile boolean running = true;

    private final List<Middleware> middlewares;

    public Server(Router router, List<Middleware> middlewares) {
        int poolSize = Integer.parseInt(PropsUtils.get("poolSize", String.valueOf(32)));
        this.router = router;
        this.pool = Executors.newFixedThreadPool(poolSize);
        this.middlewares = middlewares;
        this.parser = new HttpRequestParser();
        this.responseWriter = new HttpResponseWriter();
    }

    @Override
    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server started on port " + port);

            while (running) {
                Socket client = serverSocket.accept();
                pool.submit(() -> handleClient(client));
            }
        }
    }


    private void handleClient(Socket client) {
        try (client;
             InputStream input = client.getInputStream();
             OutputStream output = client.getOutputStream();
             BufferedReader reader = new BufferedReader(new InputStreamReader(input))) {

            System.out.println("New connection from " + client.getRemoteSocketAddress());

            boolean keepAlive = true;
            while (keepAlive) {
                HttpRequest request = parser.parse(reader);
                if (request == null) {
                    System.out.println("Empty or incomplete request, waiting for next...");
                    break;
                }

                HttpResponse response = processRequest(request);
                responseWriter.writeResponse(output, response);

                String connectionHeader = request.getHeader("Connection");
                keepAlive = connectionHeader == null || !connectionHeader.equalsIgnoreCase("close");
            }

            System.out.println("Connection closed");

        } catch (IOException e) {
            if ("Socket closed".equals(e.getMessage())) {
                log.info("Client closed connection: " + client.getRemoteSocketAddress());
            } else {
                log.log(Level.WARNING,
                        "Socket error for client " + client.getRemoteSocketAddress(),
                        e);
            }
        }
    }

    private HttpResponse processRequest(HttpRequest request) {

        String rawPath = request.path();

        // 1. parse query params
        Map<String, String> queryParams =
                QueryStringParser.parse(rawPath);
        request.setAttribute("queryParams", queryParams);

        System.out.println("queryParams: " + request.attributes());

        // 2. strip query string for routing
        String sanitized = rawPath.replaceAll("(?<=[?&])([^=&]+)=[^&]*", "$1=");

        // 3. match route
        RouteMatch match = router.match(request.method(), sanitized);
        if (match == null) {
            return HttpResponse.notFound();
        }

        System.out.println("match: " + match);

        // 4. put path params
        request.setAttribute("pathParams", match.pathParams());

        // 5. run middleware + handler
        MiddlewareChain chain =
                new MiddlewareChain(middlewares, match.handler());

        return chain.next(request);
    }


    public void stop() {
        running = false;
        pool.shutdown();
    }
}
