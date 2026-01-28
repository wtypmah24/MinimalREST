package dao;

import annotations.Component;
import annotations.Inject;
import db.PgConnection;

@Component
public class UserDao {
    private final PgConnection connection;

    @Inject
    public UserDao(PgConnection connection) {
        this.connection = connection;
    }

    public String getNameById(String id) throws Exception {
        String sql = "SELECT login FROM users WHERE id = $1";
        return connection.executePrepared(sql, id);
    }

    public String getIdByName(String name) throws Exception {
        String sql = "SELECT id FROM users WHERE login = $1";
        return connection.executePrepared(sql, name);
    }

    public String getPassByLogin(String login) throws Exception {
        String sql = "SELECT password FROM users WHERE login = $1";
        return connection.executePrepared(sql, login);
    }

    public String getRoleByLogin(String login) throws Exception {
        String sql = "SELECT role FROM users WHERE login = $1";
        return connection.executePrepared(sql, login);
    }

    public String register(UserDto userDto) throws Exception {
        String sql = """
                INSERT INTO users (login, email, role, password)
                VALUES ($1, $2, $3, $4)
                """;

        String role = userDto.role() != null ? userDto.role() : "USER";

        return connection.executePrepared(
                sql,
                userDto.login(),
                userDto.email(),
                role,
                userDto.password()
        );
    }
}

