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
        System.out.println("[sendStartupMessage] Startup message length: " + startup.length);
        out.write(startup);
        out.flush();
        System.out.println("[sendStartupMessage] Startup message sent");
    }

    void performSaslAuthentication(InputStream in, OutputStream out, ScramSha256Client scram) throws Exception {
        System.out.println("[performSaslAuthentication] Starting SASL initial exchange");
        performSaslInitialExchange(in, out, scram);
        System.out.println("[performSaslAuthentication] Starting SASL continue exchange");
        performSaslContinueExchange(in, out, scram);
        System.out.println("[performSaslAuthentication] Starting SASL final exchange");
        performSaslFinalExchange(in, scram);
        System.out.println("[performSaslAuthentication] SASL authentication steps completed");
    }

    void performSaslInitialExchange(InputStream in, OutputStream out, ScramSha256Client scram) throws Exception {
        System.out.println("[performSaslInitialExchange] Reading server SASL mechanisms");
        Message authSasl = readMessage(in);
        validateMessageType(authSasl, 'R', "Expected Authentication message (R)");

        int authCode = ByteBuffer.wrap(authSasl.body, 0, 4).getInt();
        System.out.println("[performSaslInitialExchange] Authentication code: " + authCode);
        if (authCode != 10) throw new RuntimeException("Expected SASL (10)");

        String mechanisms = new String(authSasl.body, 4, authSasl.body.length - 5, StandardCharsets.UTF_8);
        System.out.println("[performSaslInitialExchange] Server supported mechanisms: " + mechanisms);
        if (!mechanisms.contains("SCRAM-SHA-256"))
            throw new RuntimeException("Server does not support SCRAM-SHA-256");

        String clientFirstMessage = scram.createClientFirstMessage();
        System.out.println("[performSaslInitialExchange] Sending client-first-message: " + clientFirstMessage);
        sendSaslResponse(out, "SCRAM-SHA-256", clientFirstMessage);
        System.out.println("[performSaslInitialExchange] Client-first-message sent");
    }

    void performSaslContinueExchange(InputStream in, OutputStream out, ScramSha256Client scram) throws Exception {
        System.out.println("[performSaslContinueExchange] Reading SASLContinue message from server");
        Message saslContinue = readMessage(in);
        validateMessageType(saslContinue, 'R', "Expected SASLContinue (R)");

        int saslCode = ByteBuffer.wrap(saslContinue.body, 0, 4).getInt();
        System.out.println("[performSaslContinueExchange] SASL code: " + saslCode);
        if (saslCode != 11) throw new RuntimeException("Expected SASLContinue (11)");

        String serverFirstMessage = new String(saslContinue.body, 4, saslContinue.body.length - 4, StandardCharsets.UTF_8);
        System.out.println("[performSaslContinueExchange] Server-first-message: " + serverFirstMessage);

        String clientFinalMessage = scram.createClientFinalMessage(serverFirstMessage);
        System.out.println("[performSaslContinueExchange] Sending client-final-message: " + clientFinalMessage);
        sendSaslResponse(out, null, clientFinalMessage);
        System.out.println("[performSaslContinueExchange] Client-final-message sent");
    }

    void performSaslFinalExchange(InputStream in, ScramSha256Client scram) throws Exception {
        System.out.println("[performSaslFinalExchange] Reading SASLFinal message from server");
        Message saslFinal = readMessage(in);
        validateMessageType(saslFinal, 'R', "Expected SASLFinal (R)");

        int saslFinalCode = ByteBuffer.wrap(saslFinal.body, 0, 4).getInt();
        System.out.println("[performSaslFinalExchange] SASLFinal code: " + saslFinalCode);
        if (saslFinalCode != 12) throw new RuntimeException("Expected SASLFinal (12)");

        String serverFinalMessage = new String(saslFinal.body, 4, saslFinal.body.length - 4, StandardCharsets.UTF_8);
        System.out.println("[performSaslFinalExchange] Server-final-message: " + serverFinalMessage);

        scram.verifyServerFinalMessage(serverFinalMessage);
        System.out.println("[performSaslFinalExchange] Server final message verified");
    }

    void waitAuthenticationOk(InputStream in) throws Exception {
        System.out.println("[waitAuthenticationOk] Waiting for AuthenticationOk message");
        Message authOk = readMessage(in);
        validateMessageType(authOk, 'R', "Expected AuthenticationOk (R)");

        int okCode = ByteBuffer.wrap(authOk.body, 0, 4).getInt();
        System.out.println("[waitAuthenticationOk] Authentication code: " + okCode);
        if (okCode != 0) throw new RuntimeException("Authentication failed");
        System.out.println("[waitAuthenticationOk] AuthenticationOk received");
    }

    void createUsersTable(OutputStream out, InputStream in) throws Exception {
        String createTableSQL = "CREATE TABLE IF NOT EXISTS users (id SERIAL PRIMARY KEY, name VARCHAR(255));";
        System.out.println("[createUsersTable] Sending query to create table: " + createTableSQL);
        sendQuery(out, createTableSQL);
        waitReadyForQuery(in);
        System.out.println("[createUsersTable] Table created (if not exists).");
    }

    void validateMessageType(Message msg, char expectedType, String errorMsg) {
        System.out.println("[validateMessageType] Validating message type: expected=" + expectedType + ", actual=" + msg.type);
        if (msg.type != expectedType) {
            System.err.println("[validateMessageType] Validation failed: " + errorMsg + ", got: " + msg.type);
            throw new RuntimeException(errorMsg + ", got: " + msg.type);
        }
        System.out.println("[validateMessageType] Validation successful");
    }


    void sendSaslResponse(OutputStream out, String mechanism, String response) throws IOException {
        byte[] mechBytes = mechanism != null ? mechanism.getBytes(StandardCharsets.UTF_8) : new byte[0];
        byte[] respBytes = response.getBytes(StandardCharsets.UTF_8);

        int respLengthField = 4; // int32 with response length
        int mechPart = mechanism != null ? mechBytes.length + 1 : 0; // mechanism + '\0'

        int length = 4 + mechPart + respLengthField + respBytes.length;

        ByteBuffer buf = ByteBuffer.allocate(1 + length);
        buf.put((byte) 'p');
        buf.putInt(length);

        if (mechanism != null) {
            buf.put(mechBytes);
            buf.put((byte) 0);
            buf.putInt(respBytes.length);
        } else {
            buf.putInt(respBytes.length);
        }

        buf.put(respBytes);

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
        System.out.println("[readMessage] Reading message header (5 bytes)");
        byte[] header = readFully(in, 5);
        char type = (char) header[0];
        int length = ByteBuffer.wrap(header, 1, 4).getInt();
        System.out.println("[readMessage] Message type: " + type + ", length: " + length);

        if (length < 4) throw new RuntimeException("Invalid message length: " + length);

        System.out.println("[readMessage] Reading message body (" + (length - 4) + " bytes)");
        byte[] body = readFully(in, length - 4);
        if (body.length != length - 4) throw new RuntimeException("Insufficient data left in message");

        System.out.println("[readMessage] Message body (hex): " + bytesToHex(body));
        try {
            System.out.println("[readMessage] Message body (utf8): " + new String(body, StandardCharsets.UTF_8));
        } catch (Exception e) {
            System.out.println("[readMessage] Message body (utf8): <cannot decode>");
        }

        return new Message(type, body);
    }


    byte[] createStartupMessage(String user, String database) {
        System.out.println("[createStartupMessage] Creating startup message for user='" + user + "', database='" + database + "'");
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
        System.out.println("[createStartupMessage] Startup message length: " + length);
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
        System.out.println("[waitReadyForQuery] Waiting for ReadyForQuery message");
        while (true) {
            Message msg = readMessage(in);
            if (msg.type == 'Z') {
                System.out.println("[waitReadyForQuery] Ready for query received");
                break;
            } else if (msg.type == 'E') {
                System.err.println("[waitReadyForQuery] Error response from server: " + new String(msg.body, StandardCharsets.UTF_8));
                throw new RuntimeException("Error response received.");
            } else {
                System.out.println("[waitReadyForQuery] Received message type: " + msg.type);
            }
        }
    }
}