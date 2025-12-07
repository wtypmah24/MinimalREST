package db;

import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public enum SaslStep {

    REQUEST(10, "Expected Authentication message") {
        @Override
        void handle(SaslAuthenticator auth, Message msg, OutputStream out) throws Exception {
            String mechanisms = extractString(msg.body(), 4, msg.body().length - 5);
            if (!mechanisms.contains("SCRAM-SHA-256")) {
                throw new RuntimeException("Server does not support SCRAM-SHA-256");
            }
            String clientFirstMessage = auth.getScram().createClientFirstMessage();
            sendSaslResponse(out, "SCRAM-SHA-256", clientFirstMessage);
        }
    },
    CONTINUE(11, "Expected SASLContinue") {
        @Override
        void handle(SaslAuthenticator auth, Message msg, OutputStream out) throws Exception {
            String serverFirstMessage = extractString(msg.body(), 4, msg.body().length - 4);
            String clientFinalMessage = auth.getScram().createClientFinalMessage(serverFirstMessage);
            sendSaslResponse(out, null, clientFinalMessage);
        }
    },
    FINAL(12, "Expected SASLFinal") {
        @Override
        void handle(SaslAuthenticator auth, Message msg, OutputStream out) throws Exception {
            String serverFinalMessage = extractString(msg.body(), 4, msg.body().length - 4);
            auth.getScram().verifyServerFinalMessage(serverFinalMessage);
        }
    };

    final int expectedCode;
    final String errorMsg;

    SaslStep(int expectedCode, String errorMsg) {
        this.expectedCode = expectedCode;
        this.errorMsg = errorMsg;
    }

    abstract void handle(SaslAuthenticator auth, Message msg, OutputStream out) throws Exception;

    public void process(SaslAuthenticator auth, PgMessageReader reader, OutputStream out) throws Exception {
        Message msg = reader.readMessage();
        validateMessageType(msg, PgMessageType.AUTHENTICATION, errorMsg);

        int code = ByteBuffer.wrap(msg.body(), 0, 4).getInt();
        if (code != expectedCode) {
            throw new RuntimeException(errorMsg + ": expected " + expectedCode + " but got " + code);
        }

        handle(auth, msg, out);
    }

    static String extractString(byte[] bytes, int offset, int length) {
        return new String(bytes, offset, length, StandardCharsets.UTF_8);
    }

    private void validateMessageType(Message msg, PgMessageType expectedType, String errorMsg) {
        if (msg.type() != expectedType) {
            throw new RuntimeException(errorMsg + ", got: " + msg.type());
        }
    }

    private static void sendSaslResponse(OutputStream out, String mechanism, String response) throws Exception {
        byte[] respBytes = response.getBytes(StandardCharsets.UTF_8);
        ByteBuffer buf;

        if (mechanism != null) {
            byte[] mech = (mechanism + "\0").getBytes(StandardCharsets.UTF_8);
            int length = 4 + mech.length + 4 + respBytes.length;
            buf = ByteBuffer.allocate(1 + length);
            buf.put((byte) 'p');        // SASLResponse message type
            buf.putInt(length);         // message length including length field
            buf.put(mech);              // mechanism + terminating null
            buf.putInt(respBytes.length); // length of response bytes
            buf.put(respBytes);         // SASL response
        } else {
            int length = 4 + respBytes.length;
            buf = ByteBuffer.allocate(1 + length);
            buf.put((byte) 'p');        // SASLResponse message type
            buf.putInt(length);
            buf.put(respBytes);
        }
        out.write(buf.array());
        out.flush();
    }
}
