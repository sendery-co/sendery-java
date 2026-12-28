package co.sendery;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class Webhook {
    private Webhook() {}

    public static boolean verify(String secret, byte[] body, Map<String, String> headers) {
        if (secret == null || !secret.startsWith("whsec_") || body == null || headers == null) return false;
        var normalized = new TreeMap<String, String>(String.CASE_INSENSITIVE_ORDER);
        normalized.putAll(headers);
        String id = normalized.get("webhook-id");
        String timestamp = normalized.get("webhook-timestamp");
        String signatures = normalized.get("webhook-signature");
        if (id == null || id.isEmpty() || timestamp == null || !timestamp.matches("[0-9]{10}") || signatures == null
            || Math.abs(Instant.now().getEpochSecond() - Long.parseLong(timestamp)) > 300) return false;
        try {
            byte[] key = Base64.getDecoder().decode(secret.substring(6));
            if (key.length != 32) return false;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update((id + "." + timestamp + ".").getBytes(StandardCharsets.UTF_8));
            String expected = "v1," + Base64.getEncoder().encodeToString(mac.doFinal(body));
            for (String signature : signatures.split(" ")) {
                if (MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), signature.getBytes(StandardCharsets.US_ASCII))) return true;
            }
            return false;
        } catch (IllegalArgumentException | GeneralSecurityException e) {
            return false;
        }
    }
}
