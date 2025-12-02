import db.PostgresClient;
import handler.HalloHandler;
import handler.LoginHandler;
import handler.RegistrationHandler;
import router.Router;
import security.MyPasswordEncoder;
import server.HttpServer;
import server.Server;
import utils.PropsUtils;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class Application {
    public static void main(String[] args) throws IOException {
        Router router = Router.getInstance();

        Map<String, String> userPasswordMap = new HashMap<>();
        Map<String, String> userRolesMap = new HashMap<>();

        String jwtSecret = PropsUtils.get("jwt.secret", "defaultSecretKey");
        long jwtTtlSeconds = Long.parseLong(PropsUtils.get("jwt.ttlSeconds", "3600"));

        MyPasswordEncoder encoder = new MyPasswordEncoder();

        router.addRoute("GET", "/hello", new HalloHandler());
        router.addRoute("POST", "/registration", new RegistrationHandler(encoder, userPasswordMap, userRolesMap));
        router.addRoute("POST", "/login", new LoginHandler(encoder, userPasswordMap, userRolesMap, jwtSecret, jwtTtlSeconds));

        var db = new PostgresClient();
        new Thread(() -> {
            try {
                db.start();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }).start();

        int port = Integer.parseInt(PropsUtils.get("port", "8080"));
        HttpServer server = new Server(router, port, 32);
        server.start();
    }
}
