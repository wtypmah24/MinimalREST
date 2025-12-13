package db;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static db.PgMessageType.*;

public class PgQueryExecutor {
    private final PgMessageReader reader;
    private final PgMessageWriter writer;

    public PgQueryExecutor(InputStream in, OutputStream out) {
        this.reader = new PgMessageReader(in);
        this.writer = new PgMessageWriter(out);
    }

    /**
     * Executes a SQL query by sending it to the server and reading responses until the
     * ReadyForQuery message is received, signaling the end of the query.
     *
     * @param sql SQL query string
     * @return accumulated results or command completion messages as a String
     * @throws Exception if an error occurs during query execution or reading responses
     */
    public String executeQuery(String sql) throws Exception {
        writer.sendQuery(sql);

        while (true) {
            Message msg = reader.readMessage();

            switch (msg.type()) {
                case READY_FOR_QUERY:  // Indicates the end of query processing
                case ERROR:  // Error response from server
                    printErrorResponse(msg.body());
                    throw new RuntimeException("Error executing query");
                case DATA_ROW:  // Data row containing query results
                    return readRowResult(msg).toString();
                case COMMAND_COMPLETE:
                case PARAMETER_STATUS:  // Parameter status updates (usually ignored)
                case ROW_DESCRIPTION:   // Description of rows returned (ignored here)
                case EMPTY_QUERY_RESPONSE:  // Empty query response (ignored)
                case NOTICE_RESPONSE:  // Notice response messages (ignored)
                    break;

                default:
                    System.out.println("[PgQueryExecutor] Unknown message type: " + msg.type());
                    break;
            }
        }
    }

    /**
     * Waits for AuthenticationOk message from the server after authentication handshake.
     *
     * @param in InputStream from the server connection
     * @throws Exception if authentication fails or unexpected messages are received
     */
    public static void waitForAuthenticationOk(InputStream in) throws Exception {
        PgMessageReader reader = new PgMessageReader(in);
        System.out.println("[waitForAuthenticationOk] Waiting for AuthenticationOk or error...");
        while (true) {
            Message msg = reader.readMessage();
            System.out.println("[waitForAuthenticationOk] Received message type: " + msg.type());
            if (msg.type() == ERROR) {
                printErrorResponse(msg.body());
                throw new RuntimeException("Authentication error");
            }
            if (msg.type() == AUTHENTICATION) {
                int code = PgMessageReader.readInt(msg.body(), 0);
                System.out.println("[waitForAuthenticationOk] Authentication code: " + code);
                if (code != 0) throw new RuntimeException("Unexpected auth code: " + code);
            }
            if (msg.type() == READY_FOR_QUERY) {
                System.out.println("[waitForAuthenticationOk] Authentication complete, ReadyForQuery received.");
                return;  // Authentication successful
            }
        }
    }

    /**
     * Parses and prints details from an error response message body.
     * PostgreSQL error messages are key-value pairs terminated by a zero byte.
     *
     * @param body message body bytes
     */
    private static void printErrorResponse(byte[] body) {
        int i = 0;
        while (i < body.length) {
            char field = (char) body[i++];
            if (field == 0) break;  // end of fields
            int start = i;
            while (i < body.length && body[i] != 0) i++;
            String value = new String(body, start, i - start, StandardCharsets.UTF_8);
            System.err.println("-[" + field + "]- " + value);
            i++; // skip terminating zero
        }
    }

    private static StringBuilder readRowResult(Message msg) {
        ByteBuffer buffer = ByteBuffer.wrap(msg.body());
        buffer.order(ByteOrder.BIG_ENDIAN);

        StringBuilder result = new StringBuilder();

        // number of columns (Int16)
        int columns = buffer.getShort();

        for (int i = 0; i < columns; i++) {
            // length of column (Int32)
            int length = buffer.getInt();

            if (length == -1) {
                // NULL field
                result.append("NULL");
                continue;
            }

            byte[] value = new byte[length];
            buffer.get(value);

            // Append actual column value, no metadata
            result.append(new String(value, StandardCharsets.UTF_8));
        }
        return result;
    }
}