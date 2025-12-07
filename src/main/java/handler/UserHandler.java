package handler;

import dao.UserDao;
import server.HttpRequest;
import server.HttpResponse;

import java.util.HashMap;
import java.util.Map;

public class UserHandler implements Handler {

    private final UserDao userDao;

    public UserHandler(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public HttpResponse handle(HttpRequest request) throws Exception {
        // Path example: /user/123
        String path = request.path();
        System.out.println(path);
        String[] parts = path.split("/");

        if (parts.length != 3) {
            return badRequest();
        }

        String id = parts[2];
        System.out.println("id: " + id);// {id}

        String name = userDao.getNameById(id);

        if (name == null) {
            return notFound();
        }

        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");

        String body = "{ \"id\": \"" + id + "\", \"name\": \"" + name + "\" }";

        return new HttpResponse(200, "OK", headers, body);
    }

    private HttpResponse badRequest() {
        return new HttpResponse(
                400,
                "Bad Request",
                Map.of("Content-Type", "text/plain"),
                "Invalid path. Expected /user/{id}"
        );
    }

    private HttpResponse notFound() {
        return new HttpResponse(
                404,
                "Not Found",
                Map.of("Content-Type", "text/plain"),
                "User not found"
        );
    }
}
