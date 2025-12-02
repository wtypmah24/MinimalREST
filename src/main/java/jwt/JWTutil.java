package jwt;

import utils.JsonUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

public class JWTutil {
    private static final Base64.Encoder urlEncoder = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder urlDecoder = Base64.getUrlDecoder();

    public static String createToken(Map<String, Object> payloadMap, String secret) throws Exception {
        Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
        String headerJson = JsonUtils.toJson(header);
        String payloadJson = JsonUtils.toJson(payloadMap);

        String headerB64 = urlEncoder.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
        String payloadB64 = urlEncoder.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));

        String signingInput = headerB64 + "." + payloadB64;
        String signature = signHmacSha256(signingInput, secret);
        return signingInput + "." + signature;
    }

    public static Map<String, String> verifyToken(String token, String secret) throws Exception {
        String[] parts = token.split("\\.");
        if (parts.length != 3) throw new IllegalArgumentException("Invalid JWT format");

        String headerB64 = parts[0];
        String payloadB64 = parts[1];
        String signature = parts[2];

        String signingInput = headerB64 + "." + payloadB64;
        String expectedSig = signHmacSha256(signingInput, secret);
        if (!constantTimeEquals(signature, expectedSig)) {
            throw new IllegalArgumentException("Invalid JWT signature");
        }

        String payloadJson = new String(urlDecoder.decode(payloadB64), StandardCharsets.UTF_8);
        Map<String, String> payload = JsonUtils.parseFlatStringValues(payloadJson);

        if (payload.containsKey("exp")) {
            long exp = Long.parseLong(payload.get("exp"));
            long now = Instant.now().getEpochSecond();
            if (now > exp) throw new IllegalArgumentException("Token expired");
        }

        return payload;
    }

    private static boolean constantTimeEquals(String a, String b) {
        byte[] A = a.getBytes(StandardCharsets.UTF_8);
        byte[] B = b.getBytes(StandardCharsets.UTF_8);
        if (A.length != B.length) return false;
        int res = 0;
        for (int i = 0; i < A.length; i++) res |= A[i] ^ B[i];
        return res == 0;
    }

    private static String signHmacSha256(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(key);
        byte[] sig = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return urlEncoder.encodeToString(sig);
    }
}
