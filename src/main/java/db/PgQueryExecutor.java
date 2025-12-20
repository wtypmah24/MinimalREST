package db;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static db.PgMessageType.*;

public class PgQueryExecutor {
    private final PgMessageReader reader;
    private final PgMessageWriter writer;

    public PgQueryExecutor(InputStream in, OutputStream out) {
        this.reader = new PgMessageReader(in);
        this.writer = new PgMessageWriter(out);
    }

    public String executePreparedStatement(String sql, Object... params) throws Exception {
        writer.sendPreparedStatement(sql, params);

        String commandResult = null;

        while (true) {
            Message msg = reader.readMessage();

            switch (msg.type()) {

                case DATA_ROW:
                    return readRowResult(msg).toString();

                case COMMAND_COMPLETE:
                    commandResult = parseCommandComplete(msg.body());
                    break;

                case ERROR:
                    printErrorResponse(msg.body());
                    throw new RuntimeException("Error executing prepared statement");

                case READY_FOR_QUERY:
                    return commandResult;

                case PARAMETER_STATUS:
                case ROW_DESCRIPTION:
                case EMPTY_QUERY_RESPONSE:
                case PARSE_COMPLETE:
                    System.out.println("[PgQueryExecutor] ParseComplete");
                case BIND_COMPLETE:
                    System.out.println("[PgQueryExecutor] BindComplete");
                    break;
                case NOTICE_RESPONSE:
                    break;

                default:
                    System.out.println("[PgQueryExecutor] Unknown message: " + Arrays.toString(msg.body()));
            }
        }
    }


    private String parseCommandComplete(byte[] body) {
        // "INSERT 0 1\0"
        return new String(body, 0, body.length - 1, StandardCharsets.UTF_8);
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