package db;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class PgMessageWriter {
    private static final int PROTOCOL_VERSION_3 = 196608; // Protocol 3.0 encoded as int
    private static final Charset UTF8 = StandardCharsets.UTF_8;

    // Startup message keys
    private static final String USER_KEY = "user";
    private static final String DATABASE_KEY = "database";
    private static final String CLIENT_ENCODING_KEY = "client_encoding";
    private static final String CLIENT_ENCODING_VALUE = "UTF8";

    // Message type bytes (use PgMessageType enum where possible)
    private static final byte QUERY_MESSAGE_CODE = (byte) PgMessageType.QUERY.getCode();

    private final OutputStream out;

    public PgMessageWriter(OutputStream out) {
        this.out = out;
    }

    /**
     * Sends the startup message to initiate a PostgreSQL session.
     */
    public static void sendStartupMessage(OutputStream out, String user, String database) throws IOException {
        byte[] userBytes = user.getBytes(UTF8);
        byte[] databaseBytes = database.getBytes(UTF8);

        int estimatedSize = 4 // protocol version
                + (USER_KEY.length() + 1 + userBytes.length + 1)
                + (DATABASE_KEY.length() + 1 + databaseBytes.length + 1)
                + (CLIENT_ENCODING_KEY.length() + 1 + CLIENT_ENCODING_VALUE.length() + 1)
                + 1; // terminating null byte

        ByteBuffer buf = ByteBuffer.allocate(4 + estimatedSize);
        buf.putInt(PROTOCOL_VERSION_3);

        putCString(buf, USER_KEY);
        putCString(buf, user);

        putCString(buf, DATABASE_KEY);
        putCString(buf, database);

        putCString(buf, CLIENT_ENCODING_KEY);
        putCString(buf, CLIENT_ENCODING_VALUE);

        buf.put((byte) 0);

        int length = buf.position() + 4; // total length including length field
        ByteBuffer finalBuffer = ByteBuffer.allocate(length);
        finalBuffer.putInt(length);
        buf.flip();
        finalBuffer.put(buf);

        out.write(finalBuffer.array());
        out.flush();
    }

    /**
     * Sends a simple query message.
     */
    public void sendQuery(String sql) throws IOException {
        byte[] sqlBytes = sql.getBytes(UTF8);
        int length = 4 + sqlBytes.length + 1; // length field + sql + terminating zero

        ByteBuffer buf = ByteBuffer.allocate(1 + length);
        buf.put(QUERY_MESSAGE_CODE);
        buf.putInt(length);
        buf.put(sqlBytes);
        buf.put((byte) 0);

        out.write(buf.array());
        out.flush();
    }

    /**
     * Writes a null-terminated UTF-8 string to the buffer.
     */
    private static void putCString(ByteBuffer buf, String s) {
        buf.put(s.getBytes(UTF8));
        buf.put((byte) 0);
    }
}

