import di.DIContainer;
import middleware.Middleware;
import middleware.MiddlewareRegistrar;
import router.RouteRegistrar;
import router.Router;
import server.Server;

import java.util.List;

public class Application {

    public static void main(String[] args) throws Exception {

        DIContainer container = new DIContainer("/");
        Router router = Router.getInstance();
        RouteRegistrar.registerRoutes(router, container, "handler");

        List<Middleware> middlewares =
                MiddlewareRegistrar.loadMiddlewares(container, "middleware");

        Server server = new Server(router, middlewares);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutdown signal received");
            server.stop();
        }));

        server.start();
    }
}
