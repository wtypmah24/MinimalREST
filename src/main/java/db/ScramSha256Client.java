package db;

import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class ScramSha256Client {
    private final String user;
    private final String password;
    private final SecureRandom random = new SecureRandom();

    String clientNonce;
    private String clientFirstMessageBare;
    String serverSignature;

    public ScramSha256Client(String user, String password) {
        this.user = user;
        this.password = password;
    }

    private String generateNonce() {
        byte[] nonceBytes = new byte[18];
        random.nextBytes(nonceBytes);
        return Base64.getEncoder().encodeToString(nonceBytes);
    }

    public String createClientFirstMessage() {
        clientNonce = generateNonce();
        clientFirstMessageBare = "n=" + user + ",r=" + clientNonce;
        return "n,," + clientFirstMessageBare;
    }

    String parseAttribute(String message, String attr) {
        for (String part : message.split(",")) {
            if (part.startsWith(attr + "=")) {
                return part.substring(attr.length() + 1);
            }
        }
        return null;
    }

    private byte[] hi(String str, byte[] salt, int iterations) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(str.toCharArray(), salt, iterations, 256);
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        return skf.generateSecret(spec).getEncoded();
    }

    private byte[] hmac(byte[] key, byte[] msg) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(msg);
    }

    private byte[] xor(byte[] a, byte[] b) {
        byte[] result = new byte[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = (byte) (a[i] ^ b[i]);
        }
        return result;
    }

    private byte[] sha256(byte[] msg) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        return md.digest(msg);
    }

    private String b64encode(byte[] data) {
        return Base64.getEncoder().encodeToString(data);
    }

    private byte[] b64decode(String s) {
        return Base64.getDecoder().decode(s);
    }

    public String createClientFinalMessage(String serverFirstMessage) throws Exception {
        String nonce = parseAttribute(serverFirstMessage, "r");
        String saltB64 = parseAttribute(serverFirstMessage, "s");
        String iterStr = parseAttribute(serverFirstMessage, "i");
        if (nonce == null || saltB64 == null || iterStr == null) {
            throw new RuntimeException("Invalid server-first-message: missing attributes");
        }

        if (!nonce.startsWith(clientNonce)) {
            throw new RuntimeException("Server nonce does not start with client nonce");
        }

        int iterations = Integer.parseInt(iterStr);
        byte[] salt = b64decode(saltB64);

        String channelBinding = "c=biws";
        String nonceStr = "r=" + nonce;
        String clientFinalWithoutProof = channelBinding + "," + nonceStr;

        String authMessage = clientFirstMessageBare + "," + serverFirstMessage + "," + clientFinalWithoutProof;

        byte[] saltedPassword = hi(password, salt, iterations);

        byte[] clientKey = hmac(saltedPassword, "Client Key".getBytes());

        byte[] storedKey = sha256(clientKey);

        byte[] clientSignature = hmac(storedKey, authMessage.getBytes());

        byte[] clientProof = xor(clientKey, clientSignature);

        byte[] serverKey = hmac(saltedPassword, "Server Key".getBytes());

        byte[] serverSignatureBytes = hmac(serverKey, authMessage.getBytes());
        serverSignature = b64encode(serverSignatureBytes);

        return clientFinalWithoutProof + ",p=" + b64encode(clientProof);
    }

    public void verifyServerFinalMessage(String serverFinalMessage) {
        if (!serverFinalMessage.startsWith("v=")) {
            throw new RuntimeException("Invalid server-final-message: " + serverFinalMessage);
        }
        String serverVer = serverFinalMessage.substring(2);
        if (!serverVer.equals(serverSignature)) {
            throw new RuntimeException("Server signature verification failed");
        }
    }
}

