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
@Route(method = "GET", path = "/user/{id}")
public class GetUserLoginHandler extends Handler {

    private final UserDao userDao;

    @Inject
    public GetUserLoginHandler(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public HttpResponse handle(HttpRequest request) {
        String id = request.getPathParam("id");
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
            return notFound();
        }

        String body = "{ \"id\": \"" + id + "\", \"name\": \"" + name + "\" }";
        return json(body);
    }
}
