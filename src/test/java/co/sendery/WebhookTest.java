package co.sendery;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WebhookTest {
    @Test void checksOriginalBodyAndTimestamp() throws Exception {
        byte[] key = new byte[32];
        String secret = "whsec_" + Base64.getEncoder().encodeToString(key);
        byte[] body = "日本語".getBytes(StandardCharsets.UTF_8);
        for (int delta : new int[]{0, -310, 310}) {
            String ts = Long.toString(Instant.now().getEpochSecond() + delta);
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            String signature = Base64.getEncoder().encodeToString(mac.doFinal(("evt." + ts + ".日本語").getBytes(StandardCharsets.UTF_8)));
            var headers = Map.of("Webhook-Id","evt","webhook-timestamp",ts,"Webhook-Signature","v1,old v1," + signature);
            assertEquals(delta == 0, Webhook.verify(secret, body, headers));
            assertFalse(Webhook.verify(secret, new byte[0], headers));
            assertFalse(Webhook.verify("whsec_", body, headers));
        }
    }
}
