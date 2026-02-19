package cn.qingcheng.qqmusicapi.service;

import cn.qingcheng.qqmusicapi.util.Hash33Util;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class QqLoginService {
    private static final Pattern PTUICB = Pattern.compile("ptuiCB\\((.*)\\)");

    private final WebClient webClient;
    private final QqMusicClient qqMusicClient;
    private final CredentialStore credentialStore;

    private final Map<String, Map<String, String>> temp = new ConcurrentHashMap<>();

    public QqLoginService(WebClient qqmusicWebClient, QqMusicClient qqMusicClient, CredentialStore credentialStore) {
        this.webClient = qqmusicWebClient;
        this.qqMusicClient = qqMusicClient;
        this.credentialStore = credentialStore;
    }

    public Map<String, Object> getQqQr() {
        var resp = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https").host("ssl.ptlogin2.qq.com").path("/ptqrshow")
                        .queryParam("appid", "716027609")
                        .queryParam("e", "2")
                        .queryParam("l", "M")
                        .queryParam("s", "3")
                        .queryParam("d", "72")
                        .queryParam("v", "4")
                        .queryParam("t", String.valueOf(Math.random()))
                        .queryParam("daid", "383")
                        .queryParam("pt_3rd_aid", "100497308")
                        .build())
                .header("Referer", "https://xui.ptlogin2.qq.com/")
                .exchangeToMono(r -> r.toEntity(byte[].class))
                .block();

        if (resp == null) return Map.of("ok", false, "error", "no response");
        String qrsig = extractSetCookie(resp.getHeaders().getOrDefault("Set-Cookie", List.of()), "qrsig");
        if (qrsig == null || qrsig.isBlank()) return Map.of("ok", false, "error", "qrsig missing");

        String imgBase64 = Base64.getEncoder().encodeToString(Objects.requireNonNullElse(resp.getBody(), new byte[0]));
        return Map.of("ok", true, "qrsig", qrsig, "imageBase64", imgBase64, "mime", "image/png");
    }

    public Map<String, Object> checkQqQr(String qrsig) {
        if (qrsig == null || qrsig.isBlank()) return Map.of("ok", false, "error", "qrsig required");
        int ptqrtoken = Hash33Util.hash33(qrsig);
        String cookie = "qrsig=" + qrsig;

        String text = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https").host("ssl.ptlogin2.qq.com").path("/ptqrlogin")
                        .queryParam("u1", "https://graph.qq.com/oauth2.0/login_jump")
                        .queryParam("ptqrtoken", String.valueOf(ptqrtoken))
                        .queryParam("ptredirect", "0")
                        .queryParam("h", "1")
                        .queryParam("t", "1")
                        .queryParam("g", "1")
                        .queryParam("from_ui", "1")
                        .queryParam("ptlang", "2052")
                        .queryParam("action", "0-0-" + System.currentTimeMillis())
                        .queryParam("js_ver", "20102616")
                        .queryParam("js_type", "1")
                        .queryParam("pt_uistyle", "40")
                        .queryParam("aid", "716027609")
                        .queryParam("daid", "383")
                        .queryParam("pt_3rd_aid", "100497308")
                        .queryParam("has_onekey", "1")
                        .build())
                .header("Referer", "https://xui.ptlogin2.qq.com/")
                .header("Cookie", cookie)
                .retrieve().bodyToMono(String.class).block();

        if (text == null) return Map.of("ok", false, "error", "no response");
        Matcher m = PTUICB.matcher(text);
        if (!m.find()) return Map.of("ok", false, "error", "invalid response", "raw", text);

        String inner = m.group(1);
        String[] parts = inner.split(",");
        List<String> data = new ArrayList<>();
        for (String p : parts) data.add(p.trim().replace("'", ""));

        int code = safeInt(data.isEmpty() ? "" : data.get(0), -1);
        String event;
        if (code == 0 || code == 405) event = "DONE";
        else if (code == 66 || code == 408) event = "SCAN";
        else if (code == 67 || code == 404) event = "CONF";
        else if (code == 65) event = "TIMEOUT";
        else if (code == 68 || code == 403) event = "REFUSE";
        else event = "OTHER";

        if ("DONE".equals(event) && data.size() >= 3) {
            String url = data.get(2);
            String ptsigx = findQuery(url, "ptsigx");
            String uin = findQuery(url, "uin");
            if (ptsigx != null && uin != null) temp.put(qrsig, Map.of("ptsigx", ptsigx, "uin", uin));
        }

        return Map.of("ok", true, "event", event, "code", code);
    }

    public Map<String, Object> confirmQqQr(String qrsig) {
        if (qrsig == null || qrsig.isBlank()) return Map.of("ok", false, "error", "qrsig required");
        Map<String, String> saved = temp.get(qrsig);
        if (saved == null) return Map.of("ok", false, "error", "call /check until DONE first");

        String uin = saved.get("uin");
        String ptsigx = saved.get("ptsigx");

        var sigResp = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https").host("ssl.ptlogin2.graph.qq.com").path("/check_sig")
                        .queryParam("uin", uin)
                        .queryParam("pttype", "1")
                        .queryParam("service", "ptqrlogin")
                        .queryParam("nodirect", "0")
                        .queryParam("ptsigx", ptsigx)
                        .queryParam("s_url", "https://graph.qq.com/oauth2.0/login_jump")
                        .queryParam("ptlang", "2052")
                        .queryParam("ptredirect", "100")
                        .queryParam("aid", "716027609")
                        .queryParam("daid", "383")
                        .queryParam("j_later", "0")
                        .queryParam("low_login_hour", "0")
                        .queryParam("regmaster", "0")
                        .queryParam("pt_login_type", "3")
                        .queryParam("pt_aid", "0")
                        .queryParam("pt_aaid", "16")
                        .queryParam("pt_light", "0")
                        .queryParam("pt_3rd_aid", "100497308")
                        .build())
                .header("Referer", "https://xui.ptlogin2.qq.com/")
                .exchangeToMono(r -> r.toEntity(String.class))
                .block();

        if (sigResp == null) return Map.of("ok", false, "error", "check_sig failed");
        String pSkey = extractSetCookie(sigResp.getHeaders().getOrDefault("Set-Cookie", List.of()), "p_skey");
        if (pSkey == null) return Map.of("ok", false, "error", "p_skey missing");

        int gtk = Hash33Util.hash33(pSkey, 5381);

        String cookie = "p_skey=" + pSkey;
        var authResp = webClient.post()
                .uri(uriBuilder -> uriBuilder.scheme("https").host("graph.qq.com").path("/oauth2.0/authorize").build())
                .header("Cookie", cookie)
                .contentType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED)
                .bodyValue("response_type=code&client_id=100497308&redirect_uri=" + urlEncode("https://y.qq.com/portal/wx_redirect.html?login_type=1&surl=https://y.qq.com/")
                        + "&scope=get_user_info,get_app_friends&state=state&switch=&from_ptlogin=1&src=1&update_auth=1&openapi=1010_1030"
                        + "&g_tk=" + gtk + "&auth_time=" + System.currentTimeMillis() + "&ui=" + UUID.randomUUID())
                .exchangeToMono(r -> r.toBodilessEntity()).block();

        if (authResp == null) return Map.of("ok", false, "error", "authorize failed");
        String location = authResp.getHeaders().getFirst("Location");
        if (location == null) return Map.of("ok", false, "error", "Location missing");
        String code = findQuery(location, "code");
        if (code == null || code.isBlank()) return Map.of("ok", false, "error", "code missing");

        Object resp = qqMusicClient.callWithCommon("QQConnectLogin.LoginServer", "QQLogin", Map.of("code", code), Map.of("tmeLoginType", "2"), false, null);
        if (resp instanceof Map<?, ?> map) {
            tryStore(map);
        }
        temp.remove(qrsig);
        return Map.of("ok", true, "credential", resp);
    }

    private void tryStore(Map<?, ?> map) {
        long musicid = (map.get("musicid") instanceof Number n) ? n.longValue() : 0;
        String musickey = map.get("musickey") == null ? "" : String.valueOf(map.get("musickey"));
        int loginType = (map.get("loginType") instanceof Number n) ? n.intValue() : 0;
        String refreshKey = map.get("refresh_key") == null ? "" : String.valueOf(map.get("refresh_key"));
        String refreshToken = map.get("refresh_token") == null ? "" : String.valueOf(map.get("refresh_token"));
        if (musicid > 0 && !musickey.isBlank()) {
            credentialStore.setCredential(new CredentialStore.CredentialInfo(musicid, musickey, loginType, refreshKey, refreshToken));
        }
    }

    private static String extractSetCookie(List<String> setCookies, String key) {
        for (String c : setCookies) {
            if (c == null) continue;
            String[] parts = c.split(";", 2);
            String[] kv = parts[0].split("=", 2);
            if (kv.length == 2 && key.equals(kv[0])) return kv[1];
        }
        return null;
    }

    private static String findQuery(String url, String key) {
        try {
            int idx = url.indexOf('?');
            String q = (idx >= 0) ? url.substring(idx + 1) : url;
            for (String p : q.split("&")) {
                String[] kv = p.split("=", 2);
                if (kv.length == 2 && key.equals(kv[0])) {
                    return URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String urlEncode(String s) {
        return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static int safeInt(String s, int def) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return def;
        }
    }
}
