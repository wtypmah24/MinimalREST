package handler;

import annotations.Component;
import annotations.Inject;
import annotations.Public;
import annotations.Route;
import dao.UserDao;
import server.HttpRequest;
import server.HttpResponse;

@Public
@Component
@Route(method = "GET", path = "/user?name=")
public class GetUserIdByLoginHandler extends Handler {
    private final UserDao userDao;

    @Inject
    public GetUserIdByLoginHandler(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public HttpResponse handle(HttpRequest request) {
        String name = request.getQueryParam("name");
        System.out.println("name: " + name);
        if (name == null) {
            return badRequest("Expected /user?name=");
        }

        String id;
        try {
            id = userDao.getIdByName(name);
        } catch (Exception e) {
            return badRequest("Name not found");
        }
        if (id == null) {
            return notFound();
        }

        String body = "{ \"id\": \"" + id + "\", \"name\": \"" + name + "\" }";
        return json(body);
    }
}
