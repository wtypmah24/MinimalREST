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
        String query = "SELECT login FROM users WHERE id = '" + escapeSql(id) + "'";

        String result = connection.executeQuery(query);

        if (result == null || result.isEmpty()) {
            return null;
        }

        String firstLine = result.split("\n")[0];
        return firstLine.trim();
    }

    public String getPassByLogin(String login) throws Exception {
        String query = "SELECT password FROM users WHERE login = '" + escapeSql(login) + "'";

        String result = connection.executeQuery(query);
        if (result == null || result.isEmpty()) {
            return null;
        }

        String firstLine = result.split("\n")[0];
        return firstLine.trim();
    }

    public String getRoleByLogin(String login) throws Exception {
        String query = "SELECT role FROM users WHERE login = '" + escapeSql(login) + "'";
        String result = connection.executeQuery(query);

        if (result == null || result.isEmpty()) {
            return null;
        }

        String firstLine = result.split("\n")[0];
        return firstLine.trim();
    }

    public String register(UserDto userDto) throws Exception {
        String name = escapeSql(userDto.login());
        String email = escapeSql(userDto.email());
        String role = userDto.role() != null ? escapeSql(userDto.role()) : "USER";
        String password = escapeSql(userDto.password());
        System.out.println("Password: " + password);

        String query = "INSERT INTO users (login, email, role, password) VALUES ('"
                + name + "', '"
                + email + "', '"
                + role + "', '"
                + password + "')";

        return connection.executeQuery(query);
    }


    private String escapeSql(String input) {
        // Basic escaping for single quotes
        return input.replace("'", "''");
    }
}

