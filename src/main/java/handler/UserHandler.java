package handler;

import annotations.Component;
import annotations.Inject;
import annotations.Route;
import dao.UserDao;
import server.HttpRequest;
import server.HttpResponse;

@Component
@Route(method = "GET", path = "/user/2")
public class UserHandler extends Handler {

    private final UserDao userDao;

    @Inject
    public UserHandler(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public HttpResponse handle(HttpRequest request) {
        String id = getPathParam(request, 2);
        if (id == null) {
            return badRequest("Expected /user/{id}");
        }

        String name;
        try {
            name = userDao.getNameById(id);
        } catch (Exception e) {
            return badRequest("Name not found");
        }
        if (name == null) {
            return notFound("User not found");
        }

        String body = "{ \"id\": \"" + id + "\", \"name\": \"" + name + "\" }";
        return json(body);
    }
}
