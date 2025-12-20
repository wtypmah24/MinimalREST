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
    private static final byte PARSE = (byte) PgMessageType.PARSE.getCode();   // 'P'
    private static final byte BIND = (byte) PgMessageType.BIND.getCode();     // 'B'
    private static final byte EXECUTE = (byte) PgMessageType.EXECUTE.getCode(); // 'E'
    private static final byte SYNC = (byte) PgMessageType.SYNC.getCode();     // 'S'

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
                + (USER_KEY.length() + 1 + userBytes.length + 1) + (DATABASE_KEY.length() + 1 + databaseBytes.length + 1) + (CLIENT_ENCODING_KEY.length() + 1 + CLIENT_ENCODING_VALUE.length() + 1) + 1; // terminating null byte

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


    public void sendPreparedStatement(String sql, Object... params) throws Exception {

        String stmt = "";   // unnamed
        String portal = ""; // unnamed

        sendParse(stmt, sql);
        sendBind(portal, stmt, params);
        sendExecute(portal);
        sendSync();
    }

    public void sendParse(String statementName, String sql) throws IOException {
        byte[] sqlBytes = sql.getBytes(UTF8);
        byte[] nameBytes = statementName.getBytes(UTF8);

        int length = 4 + nameBytes.length + 1 + sqlBytes.length + 1 + 2; // param type count

        ByteBuffer buf = ByteBuffer.allocate(1 + length);
        buf.put(PARSE);
        buf.putInt(length);
        buf.put(nameBytes).put((byte) 0);
        buf.put(sqlBytes).put((byte) 0);
        buf.putShort((short) 0); // let server infer param types

        out.write(buf.array());
        out.flush();
    }

    public void sendBind(String portal, String statement, Object[] params) throws IOException {
        byte[] portalBytes = portal.getBytes(UTF8);
        byte[] stmtBytes = statement.getBytes(UTF8);

        int paramsSize = 0;
        for (Object p : params) {
            paramsSize += 4;
            if (p != null) {
                paramsSize += p.toString().getBytes(UTF8).length;
            }
        }

        int length = 4 + portalBytes.length + 1 + stmtBytes.length + 1 + 2 +                // format count
                2 + paramsSize +   // param count + values
                2;                 // result format count

        ByteBuffer buf = ByteBuffer.allocate(1 + length);
        buf.put(BIND);
        buf.putInt(length);

        buf.put(portalBytes).put((byte) 0);
        buf.put(stmtBytes).put((byte) 0);

        buf.putShort((short) 0); // all params text
        buf.putShort((short) params.length);

        for (Object p : params) {
            if (p == null) {
                buf.putInt(-1);
            } else {
                byte[] val = p.toString().getBytes(UTF8);
                buf.putInt(val.length);
                buf.put(val);
            }
        }

        buf.putShort((short) 0); // result format text

        out.write(buf.array());
        out.flush();
    }

    public void sendExecute(String portal) throws IOException {
        byte[] portalBytes = portal.getBytes(UTF8);

        int length = 4 + portalBytes.length + 1 + 4;

        ByteBuffer buf = ByteBuffer.allocate(1 + length);
        buf.put(EXECUTE);
        buf.putInt(length);
        buf.put(portalBytes).put((byte) 0);
        buf.putInt(0); // fetch all rows

        out.write(buf.array());
        out.flush();
    }

    public void sendSync() throws IOException {
        ByteBuffer buf = ByteBuffer.allocate(1 + 4);
        buf.put(SYNC);
        buf.putInt(4);

        out.write(buf.array());
        out.flush();
    }

    public void begin() throws Exception {
        sendQuery("BEGIN");
    }

    public void commit() throws Exception {
        sendQuery("COMMIT");
    }

    public void rollback() throws Exception {
        sendQuery("ROLLBACK");
    }

    /**
     * Writes a null-terminated UTF-8 string to the buffer.
     */
    private static void putCString(ByteBuffer buf, String s) {
        buf.put(s.getBytes(UTF8));
        buf.put((byte) 0);
    }
}

