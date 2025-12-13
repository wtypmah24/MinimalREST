package handler;

import annotations.Component;
import annotations.Inject;
import annotations.Public;
import dao.UserDao;
import dao.UserDto;
import annotations.Route;
import security.MyPasswordEncoder;
import server.HttpRequest;
import server.HttpResponse;

import java.util.Map;

import static utils.Parser.parseJsonBody;

@Public
@Component
@Route(method = "POST", path = "/registration")
public class RegisHandler extends Handler {
    private final MyPasswordEncoder encoder;
    private final UserDao userDao;

    @Inject
    public RegisHandler(MyPasswordEncoder encoder, UserDao userDao) {
        this.encoder = encoder;
        this.userDao = userDao;
    }

    @Override
    public HttpResponse handle(HttpRequest request) {
        UserDto dto;
        if (request.body() != null && !request.body().isEmpty()) {
            dto = parseCredentials(request.body());
            return process(dto);
        } else {
            return badRequest("Bad inputs for registration");
        }
    }

    protected HttpResponse process(UserDto dto) {
        System.out.println("user to create: " + dto.toString());
        String hash;

        try {
            hash = encoder.hashPassword(dto.password());
        } catch (Exception e) {
            return error(500, "Internal server problem", e.getMessage());
        }
        UserDto newUser = new UserDto(dto.login(), dto.email(), hash, dto.role());
        try {
            userDao.register(newUser);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return created("User registered");
    }

    protected UserDto parseCredentials(String body) {
        Map<String, String> params = parseJsonBody(body);
        return new UserDto(params.get("login"), params.get("email"), params.get("password"), params.get("role"));
    }
}
