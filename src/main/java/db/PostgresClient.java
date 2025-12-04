package db;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class PostgresClient {
    private final String host = "localhost";
    private final int port = 5432;
    private final String user = "taras";
    private final String password = "1";
    private final String database = "mini_rest";


    public void start() throws Exception {
        System.out.println("[start] Connecting to " + host + ":" + port);
        try (Socket socket = new Socket(host, port)) {
            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream();

            System.out.println("[start] Sending startup message");
            sendStartupMessage(out);
            ScramSha256Client scram = new ScramSha256Client(user, password);

            System.out.println("[start] Performing SASL authentication");
            performSaslAuthentication(in, out, scram);

            System.out.println("[start] Waiting for AuthenticationOk message");
            waitAuthenticationOk(in);

            System.out.println("[start] Authentication successful!");

            System.out.println("[start] Creating users table if not exists");
            createUsersTable(out, in);

            System.out.println("[start] All done, closing connection.");
        }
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

    void waitAuthenticationOk(InputStream in) throws Exception {
        Message authOk = readMessage(in);
        validateMessageType(authOk, 'R', "Expected AuthenticationOk (R)");

        int okCode = ByteBuffer.wrap(authOk.body, 0, 4).getInt();
        if (okCode != 0) throw new RuntimeException("Authentication failed");
    }

    void createUsersTable(OutputStream out, InputStream in) throws Exception {
        String createTableSQL = "CREATE TABLE IF NOT EXISTS users (id SERIAL PRIMARY KEY, name VARCHAR(255));";
        sendQuery(out, createTableSQL);
        waitReadyForQuery(in);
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

    static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02X ", b));
        return sb.toString().trim();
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

    void waitReadyForQuery(InputStream in) throws Exception {
        while (true) {
            Message msg = readMessage(in);
            if (msg.type == 'Z') {
                System.out.println("[waitReadyForQuery] Ready for query received");
                break;
            } else if (msg.type == 'E') {
                System.err.println("-[waitReadyForQuery] Error response from server: " + new String(msg.body, StandardCharsets.UTF_8));
                throw new RuntimeException("Error response received.");
            } else {
                System.out.println("[waitReadyForQuery] Received message type: " + msg.type);
            }
        }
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