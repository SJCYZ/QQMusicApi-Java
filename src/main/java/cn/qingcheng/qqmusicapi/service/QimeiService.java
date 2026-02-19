package cn.qingcheng.qqmusicapi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

@Service
public class QimeiService {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    // Public key DER (base64), extracted from PEM to avoid multiline / escape issues
    private static final String PUBLIC_KEY_DER_B64 =
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDEIxgwoutfwoJxcGQeedgP7FG9" +
            "qaIuS0qzfR8gWkrkTZKM2iWHn2ajQpBRZjMSoSf6+KJGvar2ORhBfpDXyVtZCKpq" +
            "LQ+FLkpncClKVIrBwv6PHyUvuCb0rIarmgDnzkfQAqVufEtR64iazGDKatvJ9y6B" +
            "9NMbHddGSAUmRTCrHQIDAQAB";

    private static final String SECRET = "ZdJqM15EeO2zWc08";
    private static final String APP_KEY = "0AND0HD6FE4HY80F";

    private final WebClient webClient;

    @Value("${qqmusic.qimei36:6c9d3cd110abca9b16311cee10001e717614}")
    private String qimei36;

    public QimeiService(WebClient qqmusicWebClient) {
        this.webClient = qqmusicWebClient;
    }

    public String getQimei36() {
        return qimei36;
    }

    public Map<String, Object> refresh(String version) {
        try {
            Map<String, Object> payload = buildPayload(version);

            String cryptKey = randomHex(16);
            String nonce = randomHex(16);
            long ts = System.currentTimeMillis() / 1000;

            String key = Base64.getEncoder().encodeToString(rsaEncrypt(cryptKey.getBytes(StandardCharsets.UTF_8)));
            String params = Base64.getEncoder().encodeToString(aesEncrypt(cryptKey.getBytes(StandardCharsets.UTF_8), MAPPER.writeValueAsBytes(payload)));
            String extra = "{\"appKey\":\"" + APP_KEY + "\"}";

            String sign = md5Hex(key + params + (ts * 1000) + nonce + SECRET + extra);
            String headerSign = md5Hex("qimei_qq_androidpzAuCmaFAaFaHrdakPjLIEqKrGnSOOvH" + ts);

            Map<String, Object> body = Map.of(
                    "app", 0,
                    "os", 1,
                    "qimeiParams", Map.of(
                            "key", key,
                            "params", params,
                            "time", String.valueOf(ts),
                            "nonce", nonce,
                            "sign", sign,
                            "extra", extra
                    )
            );

            Object resp = webClient.post()
                    .uri(uriBuilder -> uriBuilder.scheme("https").host("api.tencentmusic.com").path("/tme/trpc/proxy").build())
                    .header("method", "GetQimei")
                    .header("service", "trpc.tme_datasvr.qimeiproxy.QimeiProxy")
                    .header("appid", "qimei_qq_android")
                    .header("sign", headerSign)
                    .header("user-agent", "QQMusic")
                    .header("timestamp", String.valueOf(ts))
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Object.class)
                    .block();

            if (resp instanceof Map<?, ?> m) {
                Object data = m.get("data");
                if (data instanceof String s) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> inner = MAPPER.readValue(s, Map.class);
                    @SuppressWarnings("unchecked")
                    Map<String, Object> innerData = (Map<String, Object>) inner.get("data");
                    String q36 = String.valueOf(innerData.getOrDefault("q36", ""));
                    String q16 = String.valueOf(innerData.getOrDefault("q16", ""));
                    if (!q36.isBlank()) {
                        this.qimei36 = q36;
                    }
                    return Map.of("ok", true, "q36", q36, "q16", q16);
                }
            }

            return Map.of("ok", false, "error", "unexpected response", "resp", resp);
        } catch (Exception e) {
            return Map.of("ok", false, "error", e.getMessage());
        }
    }

    private Map<String, Object> buildPayload(String version) {
        Map<String, Object> reserved = new LinkedHashMap<>();
        reserved.put("harmony", "0");
        reserved.put("clone", "0");
        reserved.put("containe", "");
        reserved.put("multiUser", "0");
        reserved.put("host", "se.infra");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("androidId", randomHex(16));
        payload.put("platformId", 1);
        payload.put("appKey", APP_KEY);
        payload.put("appVersion", version);
        payload.put("beaconIdSrc", "k1:" + System.currentTimeMillis());
        payload.put("brand", "Xiaomi");
        payload.put("channelId", "10003505");
        payload.put("cid", "");
        payload.put("imei", randomDigits(15));
        payload.put("imsi", "");
        payload.put("mac", "");
        payload.put("model", "MI 6");
        payload.put("networkType", "unknown");
        payload.put("oaid", "");
        payload.put("osVersion", "Android 10,level 29");
        payload.put("qimei", "");
        payload.put("qimei36", "");
        payload.put("sdkVersion", "1.2.13.6");
        payload.put("targetSdkVersion", "33");
        payload.put("audit", "");
        payload.put("userId", "{}");
        payload.put("packageId", "com.tencent.qqmusic");
        payload.put("deviceType", "Phone");
        payload.put("sdkName", "");
        payload.put("reserved", safeJson(reserved));
        return payload;
    }

    private static byte[] rsaEncrypt(byte[] content) throws Exception {
        byte[] der = Base64.getDecoder().decode(PUBLIC_KEY_DER_B64);
        PublicKey key = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        return cipher.doFinal(content);
    }

    private static byte[] aesEncrypt(byte[] key, byte[] content) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(key));
        return cipher.doFinal(content);
    }

    private static String md5Hex(String s) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] dig = md.digest(s.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder(dig.length * 2);
        for (byte b : dig) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static String safeJson(Object o) {
        try {
            return MAPPER.writeValueAsString(o);
        } catch (Exception e) {
            return "{}";
        }
    }

    private static String randomHex(int len) {
        String chars = "abcdef1234567890";
        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }

    private static String randomDigits(int len) {
        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append(r.nextInt(10));
        return sb.toString();
    }
}
