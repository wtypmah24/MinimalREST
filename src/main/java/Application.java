import dao.UserDao;
import db.PgClientPool;
import db.PgConnection;
import db.PostgresClient;
import handler.HalloHandler;
import handler.LoginHandler;
import handler.RegistrationHandler;
import handler.UserHandler;
import router.Router;
import security.MyPasswordEncoder;
import server.HttpServer;
import server.Server;
import utils.PropsUtils;

import java.util.HashMap;
import java.util.Map;

public class Application {
    public static void main(String[] args) throws Exception {
        Router router = Router.getInstance();

        Map<String, String> userPasswordMap = new HashMap<>();
        Map<String, String> userRolesMap = new HashMap<>();

        String jwtSecret = PropsUtils.get("jwt.secret", "defaultSecretKey");
        long jwtTtlSeconds = Long.parseLong(PropsUtils.get("jwt.ttlSeconds", "3600"));

        MyPasswordEncoder encoder = new MyPasswordEncoder();

        UserDao dao;
        try (PgClientPool clientPool = new PgClientPool("localhost", 5432, "taras", "1", "mini_rest", 2)) {
            PgConnection connection = new PgConnection(clientPool);
            dao = new UserDao(connection);
        }

        router.addRoute("GET", "/hello", new HalloHandler());
        router.addRoute("GET", "/user/1", new UserHandler(dao));
        router.addRoute("POST", "/registration", new RegistrationHandler(encoder, userPasswordMap, userRolesMap));
        router.addRoute("POST", "/login", new LoginHandler(encoder, userPasswordMap, userRolesMap, jwtSecret, jwtTtlSeconds));

        int port = Integer.parseInt(PropsUtils.get("port", "8080"));
        HttpServer server = new Server(router, port, 32);
        server.start();
    }
}
