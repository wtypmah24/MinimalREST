package db;

import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class ScramSha256Client {

    private static final String ATTR_NONCE = "r";
    private static final String ATTR_SALT = "s";
    private static final String ATTR_ITERATION = "i";

    private static final String CLIENT_KEY = "Client Key";
    private static final String SERVER_KEY = "Server Key";

    // Channel binding flag for "n,," (no channel binding) base64-encoded as "biws"
    private static final String CHANNEL_BINDING = "c=biws";

    private final String user;
    private final String password;
    private final SecureRandom random = new SecureRandom();

    private String clientNonce;
    private String clientFirstMessageBare;
    private String serverSignature;

    public ScramSha256Client(String user, String password) {
        this.user = user;
        this.password = password;
    }

    /**
     * Generates a random nonce for the client.
     *
     * @return Base64-encoded random nonce string.
     */
    private String generateNonce() {
        byte[] nonceBytes = new byte[18];
        random.nextBytes(nonceBytes);
        return Base64.getEncoder().encodeToString(nonceBytes);
    }

    /**
     * Constructs the client's first SCRAM message according to RFC 5802.
     * Format: "n,," + client-first-message-bare.
     *
     * @return The client-first-message string to send to the server.
     */
    public String createClientFirstMessage() {
        clientNonce = generateNonce();
        clientFirstMessageBare = "n=" + user + ",r=" + clientNonce;
        return "n,," + clientFirstMessageBare;
    }

    /**
     * Extracts a specific attribute's value from a SCRAM message.
     *
     * @param message The SCRAM message string.
     * @param attr    The attribute key to find (e.g. "r", "s", "i").
     * @return The value associated with the attribute or null if not found.
     */
    String parseAttribute(String message, String attr) {
        for (String part : message.split(",")) {
            if (part.startsWith(attr + "=")) {
                return part.substring(attr.length() + 1);
            }
        }
        return null;
    }

    /**
     * Computes the PBKDF2-HMAC-SHA256 hash of the password using the given salt and iteration count.
     *
     * @param password   The password string.
     * @param salt       The salt bytes.
     * @param iterations The number of PBKDF2 iterations.
     * @return The derived key bytes.
     * @throws Exception if cryptographic operations fail.
     */
    private byte[] hi(String password, byte[] salt, int iterations) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        return skf.generateSecret(spec).getEncoded();
    }

    /**
     * Computes the HMAC-SHA256 of the given message using the specified key.
     *
     * @param key The key bytes.
     * @param msg The message bytes.
     * @return The HMAC-SHA256 result.
     * @throws Exception if cryptographic operations fail.
     */
    private byte[] hmac(byte[] key, byte[] msg) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(msg);
    }

    /**
     * XORs two byte arrays of equal length.
     *
     * @param a First byte array.
     * @param b Second byte array.
     * @return Result of XOR operation.
     */
    private byte[] xor(byte[] a, byte[] b) {
        byte[] result = new byte[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = (byte) (a[i] ^ b[i]);
        }
        return result;
    }

    /**
     * Computes the SHA-256 hash of the given message.
     *
     * @param msg Input bytes.
     * @return SHA-256 hash bytes.
     * @throws Exception if cryptographic operations fail.
     */
    private byte[] sha256(byte[] msg) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        return md.digest(msg);
    }

    /**
     * Base64 encodes the input bytes.
     *
     * @param data Bytes to encode.
     * @return Base64-encoded string.
     */
    private String b64encode(byte[] data) {
        return Base64.getEncoder().encodeToString(data);
    }

    /**
     * Base64 decodes the input string.
     *
     * @param s Base64 string.
     * @return Decoded bytes.
     */
    private byte[] b64decode(String s) {
        return Base64.getDecoder().decode(s);
    }

    /**
     * Creates the client's final SCRAM message using the server's first message.
     * It computes the client proof and server signature for authentication.
     *
     * @param serverFirstMessage The server-first-message string from the server.
     * @return The client-final-message string to send to the server.
     * @throws Exception If message parsing or cryptographic operations fail.
     */
    public String createClientFinalMessage(String serverFirstMessage) throws Exception {
        String nonce = parseAttribute(serverFirstMessage, ATTR_NONCE);
        String saltB64 = parseAttribute(serverFirstMessage, ATTR_SALT);
        String iterStr = parseAttribute(serverFirstMessage, ATTR_ITERATION);

        if (nonce == null || saltB64 == null || iterStr == null) {
            throw new RuntimeException("Invalid server-first-message: missing required attributes");
        }

        if (!nonce.startsWith(clientNonce)) {
            throw new RuntimeException("Server nonce does not start with client nonce");
        }

        int iterations = Integer.parseInt(iterStr);
        byte[] salt = b64decode(saltB64);

        String nonceStr = ATTR_NONCE + "=" + nonce;
        String clientFinalWithoutProof = CHANNEL_BINDING + "," + nonceStr;

        String authMessage = clientFirstMessageBare + "," + serverFirstMessage + "," + clientFinalWithoutProof;

        byte[] saltedPassword = hi(password, salt, iterations);

        byte[] clientKey = hmac(saltedPassword, CLIENT_KEY.getBytes(StandardCharsets.UTF_8));

        byte[] storedKey = sha256(clientKey);

        byte[] clientSignature = hmac(storedKey, authMessage.getBytes(StandardCharsets.UTF_8));

        byte[] clientProof = xor(clientKey, clientSignature);

        byte[] serverKey = hmac(saltedPassword, SERVER_KEY.getBytes(StandardCharsets.UTF_8));

        byte[] serverSignatureBytes = hmac(serverKey, authMessage.getBytes(StandardCharsets.UTF_8));
        serverSignature = b64encode(serverSignatureBytes);

        return clientFinalWithoutProof + ",p=" + b64encode(clientProof);
    }

    /**
     * Verifies the server's final SCRAM message containing the server signature.
     *
     * @param serverFinalMessage The server-final-message string received from the server.
     * @throws RuntimeException if the message is invalid or the signature verification fails.
     */
    public void verifyServerFinalMessage(String serverFinalMessage) {
        if (!serverFinalMessage.startsWith("v=")) {
            throw new RuntimeException("Invalid server-final-message format: " + serverFinalMessage);
        }
        String serverVer = serverFinalMessage.substring(2);
        if (!serverVer.equals(serverSignature)) {
            throw new RuntimeException("Server signature verification failed");
        }
    }
}

