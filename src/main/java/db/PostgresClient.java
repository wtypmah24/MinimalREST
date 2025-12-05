package db;

import utils.PropsUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * <a href="https://www.postgresql.org/docs/current/protocol-message-formats.html">Read more</a>
 */
public class PostgresClient implements AutoCloseable {
    private Socket socket;
    private InputStream in;
    private OutputStream out;
    private final String host = PropsUtils.get("db.host", "localhost");
    private final int port = Integer.parseInt(PropsUtils.get("db.port", "5432"));
    private final String user = PropsUtils.get("db.user", "root");
    private final String database = PropsUtils.get("db.database", "postgres");
    private final ScramSha256Client scram;

    public PostgresClient() {
        String password = PropsUtils.get("db.password", "root");
        this.scram = new ScramSha256Client(user, password);
    }

    public void connect() throws Exception {
        socket = new Socket(host, port);
        in = socket.getInputStream();
        out = socket.getOutputStream();

        sendStartupMessage(out);
        performSaslAuthentication(in, out, scram);
        waitAuthenticationOk(in);
        System.out.println("Connected and authenticated");
    }

    @Override
    public void close() throws Exception {
        if (socket != null) {
            socket.close();
        }
    }

    public String query(String sql) throws Exception {
        sendQuery(out, sql);
        StringBuilder result = new StringBuilder();
        while (true) {
            Message msg = readMessage(in);
            System.out.println("[query] message type: " + msg.type);
            System.out.println("[query] message body: " + Arrays.toString(msg.body));
            if (msg.type == 'Z') {
                break;
            } else if (msg.type == 'E') {
                printErrorResponse(msg.body);
                throw new RuntimeException("Error executing query");
            } else if (msg.type == 'D') {
                result.append(new String(msg.body, StandardCharsets.UTF_8));
            } else if (msg.type == 'C') {
                result.append("Command complete: ").append(new String(msg.body, StandardCharsets.UTF_8)).append("\n");
            }
        }
        return result.toString();
    }


    void sendStartupMessage(OutputStream out) throws IOException {
        byte[] startup = createStartupMessage(user, database);
        out.write(startup);
        out.flush();
    }

    void performSaslAuthentication(InputStream in, OutputStream out, ScramSha256Client scram) throws Exception {
        performSaslInitialExchange(in, out, scram);
        performSaslContinueExchange(in, out, scram);
        performSaslFinalExchange(in, scram);
    }

    void performSaslInitialExchange(InputStream in, OutputStream out, ScramSha256Client scram) throws Exception {
        Message authSasl = readMessage(in);
        validateMessageType(authSasl, 'R', "Expected Authentication message (R)");

        int authCode = ByteBuffer.wrap(authSasl.body, 0, 4).getInt();
        if (authCode != 10) throw new RuntimeException("Expected SASL (10)");

        String mechanisms = new String(authSasl.body, 4, authSasl.body.length - 5, StandardCharsets.UTF_8);
        if (!mechanisms.contains("SCRAM-SHA-256"))
            throw new RuntimeException("Server does not support SCRAM-SHA-256");

        String clientFirstMessage = scram.createClientFirstMessage();
        sendSaslResponse(out, "SCRAM-SHA-256", clientFirstMessage);
    }

    void performSaslContinueExchange(InputStream in, OutputStream out, ScramSha256Client scram) throws Exception {
        Message saslContinue = readMessage(in);
        validateMessageType(saslContinue, 'R', "Expected SASLContinue (R)");

        int saslCode = ByteBuffer.wrap(saslContinue.body, 0, 4).getInt();
        if (saslCode != 11) throw new RuntimeException("Expected SASLContinue (11)");

        String serverFirstMessage = new String(saslContinue.body, 4, saslContinue.body.length - 4, StandardCharsets.UTF_8);

        String clientFinalMessage = scram.createClientFinalMessage(serverFirstMessage);
        sendSaslResponse(out, null, clientFinalMessage);
    }

    void performSaslFinalExchange(InputStream in, ScramSha256Client scram) throws Exception {
        Message saslFinal = readMessage(in);
        validateMessageType(saslFinal, 'R', "Expected SASLFinal (R)");

        int saslFinalCode = ByteBuffer.wrap(saslFinal.body, 0, 4).getInt();
        if (saslFinalCode != 12) throw new RuntimeException("Expected SASLFinal (12)");

        String serverFinalMessage = new String(saslFinal.body, 4, saslFinal.body.length - 4, StandardCharsets.UTF_8);

        scram.verifyServerFinalMessage(serverFinalMessage);
    }

    public void waitAuthenticationOk(InputStream in) throws Exception {
        while (true) {
            Message msg = readMessage(in);

            if (msg.type == 'E') {
                printErrorResponse(msg.body);
                throw new RuntimeException("Authentication error");
            }

            if (msg.type == 'R') {
                int code = ByteBuffer.wrap(msg.body).getInt();
                if (code != 0)
                    throw new RuntimeException("Unexpected auth code: " + code);
            }

            if (msg.type == 'Z') {
                return;
            }
        }
    }


    void validateMessageType(Message msg, char expectedType, String errorMsg) {
        if (msg.type != expectedType) {
            printErrorResponse(msg.body);
            throw new RuntimeException(errorMsg + ", got: " + msg.type);
        }
    }

    void sendSaslResponse(OutputStream out, String mechanism, String response) throws IOException {
        byte[] respBytes = response.getBytes(StandardCharsets.UTF_8);
        ByteBuffer buf;

        if (mechanism != null) {
            // SASL initial (with mechanism)
            byte[] mech = (mechanism + "\0").getBytes(StandardCharsets.UTF_8);
            int length = 4 + mech.length + 4 + respBytes.length;

            buf = ByteBuffer.allocate(1 + length);
            buf.put((byte) 'p');
            buf.putInt(length);
            buf.put(mech);
            buf.putInt(respBytes.length);
            buf.put(respBytes);
        } else {
            // SASL continue / final (no mechanism, no null)
            int length = 4 + respBytes.length;

            buf = ByteBuffer.allocate(1 + length);
            buf.put((byte) 'p');
            buf.putInt(length);
            buf.put(respBytes);
        }

        out.write(buf.array());
        out.flush();
    }

    static class Message {
        char type;
        byte[] body;

        Message(char type, byte[] body) {
            this.type = type;
            this.body = body;
        }
    }

    Message readMessage(InputStream in) throws Exception {
        byte[] header = readFully(in, 5);
        char type = (char) header[0];
        int length = ByteBuffer.wrap(header, 1, 4).getInt();

        if (length < 4) throw new RuntimeException("Invalid message length: " + length);

        byte[] body = readFully(in, length - 4);
        if (body.length != length - 4) throw new RuntimeException("Insufficient data left in message");

        return new Message(type, body);
    }


    byte[] createStartupMessage(String user, String database) {
        ByteBuffer buf = ByteBuffer.allocate(1024);
        buf.position(4);
        buf.putInt(196608);

        putCString(buf, "user");
        putCString(buf, user);

        putCString(buf, "database");
        putCString(buf, database);

        putCString(buf, "client_encoding");
        putCString(buf, "UTF8");

        buf.put((byte) 0);

        int length = buf.position();
        buf.putInt(0, length);

        byte[] arr = new byte[length];
        buf.position(0);
        buf.get(arr);
        return arr;
    }

    static void putCString(ByteBuffer buf, String s) {
        buf.put(s.getBytes(StandardCharsets.UTF_8));
        buf.put((byte) 0);
    }


    static byte[] readFully(InputStream in, int length) throws IOException {
        byte[] data = new byte[length];
        int offset = 0;
        while (offset < length) {
            int r = in.read(data, offset, length - offset);
            if (r == -1) throw new IOException("Stream closed before reading all bytes");
            offset += r;
        }
        return data;
    }

    void sendQuery(OutputStream out, String sql) throws IOException {
        System.out.println("[sendQuery] Sending query: " + sql);
        byte[] sqlBytes = sql.getBytes(StandardCharsets.UTF_8);
        int length = 4 + sqlBytes.length + 1;
        ByteBuffer buf = ByteBuffer.allocate(1 + length);
        buf.put((byte) 'Q');
        buf.putInt(length);
        buf.put(sqlBytes);
        buf.put((byte) 0);
        out.write(buf.array());
        out.flush();
        System.out.println("[sendQuery] Query sent, length=" + (1 + length));
    }


    void printErrorResponse(byte[] body) {
        int i = 0;
        while (i < body.length) {
            char field = (char) body[i++];
            if (field == 0) break;
            int start = i;
            while (i < body.length && body[i] != 0) i++;
            String value = new String(body, start, i - start, StandardCharsets.UTF_8);
            System.err.println("-[" + field + "]- " + value);
            i++; // skip zero
        }
    }
}