package dao;

import db.PgConnection;

public class UserDao {
    private final PgConnection connection;

    public UserDao(PgConnection connection) {
        this.connection = connection;
    }

    /**
     * Returns the username for the given user ID.
     *
     * @param id user ID
     * @return username or null if not found
     * @throws Exception if query execution fails
     */
    public String getNameById(String id) throws Exception {
        // WARNING: Simple string concatenation can cause SQL injection, use prepared statements in real code
        String query = "SELECT name FROM users WHERE id = '" + escapeSql(id) + "'";

        String result = connection.executeQuery(query);
        // Assuming executeQuery returns all rows concatenated as a string,
        // You may want to parse it properly according to your actual result format

        // For example, if result is a CSV or just a single value:
        if (result == null || result.isEmpty()) {
            return null;
        }

        // If the result contains multiple lines, take the first:
        String firstLine = result.split("\n")[0];
        return firstLine.trim();
    }

    private String escapeSql(String input) {
        // Basic escaping for single quotes
        return input.replace("'", "''");
    }
}

