import di.DIContainer;
import middleware.Middleware;
import middleware.MiddlewareRegistrar;
import router.RouteRegistrar;
import router.Router;
import server.Server;
import utils.PropsUtils;

import java.util.List;

public class Application {

    public static void main(String[] args) throws Exception {

        DIContainer container = new DIContainer("/");
        Router router = Router.getInstance();
        RouteRegistrar.registerRoutes(router, container, "handler");

        List<Middleware> middlewares =
                MiddlewareRegistrar.loadMiddlewares(container, "middleware");

        int port = Integer.parseInt(PropsUtils.get("port", String.valueOf(8080)));

        new Server(router, port, 32, middlewares).start();
    }
}
