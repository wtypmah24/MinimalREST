package server;

import handler.Handler;
import middleware.Middleware;
import middleware.MiddlewareChain;
import router.Router;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server implements HttpServer {
    private final Router router;
    private final ExecutorService pool;
    private final int port;
    private final HttpRequestParser parser;
    private final HttpResponseWriter responseWriter;

    private final List<Middleware> middlewares;

    public Server(Router router, int port, int poolSize, List<Middleware> middlewares) {
        this.router = router;
        this.port = port;
        this.pool = Executors.newFixedThreadPool(poolSize);
        this.middlewares = middlewares;
        this.parser = new HttpRequestParser();
        this.responseWriter = new HttpResponseWriter();
    }

    @Override
    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server started on port " + port);

            while (true) {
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

            while (true) {
                HttpRequest request = parser.parse(reader);
                if (request == null) {
                    System.out.println("Empty or incomplete request, waiting for next...");
                    break;
                }

                Handler handler = router.getHandler(request.method(), request.path());
                if (handler == null) {
                    responseWriter.writeNotFound(output);
                    break;
                }

                MiddlewareChain chain =
                        new MiddlewareChain(middlewares, handler);

                HttpResponse response = chain.next(request);
                System.out.println(response);
                responseWriter.writeResponse(output, response);

                String connectionHeader = request.getHeader("Connection");
                System.out.println("connectionHeader: " + connectionHeader);
                if (connectionHeader == null || connectionHeader.equalsIgnoreCase("close")) {
                    System.out.println("Connection closed");
                    break;
                }
            }

        } catch (SocketException e) {
            if ("Socket closed".equals(e.getMessage())) {
                System.out.println("Client closed connection prematurely: " + client.getRemoteSocketAddress());
            } else {
                e.printStackTrace();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
