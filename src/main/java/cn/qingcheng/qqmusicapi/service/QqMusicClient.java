package cn.qingcheng.qqmusicapi.service;

import cn.qingcheng.qqmusicapi.model.BatchRequest;
import cn.qingcheng.qqmusicapi.model.RpcRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;

@Service
public class QqMusicClient {

    public static final String BUILD_MARKER = "QqMusicClient@2026-02-19T20-58_fix_v1";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final WebClient webClient;
    private final CredentialStore credentialStore;
    private final SignService signService;

    @Value("${qqmusic.endpoint}")
    private String endpoint;

    @Value("${qqmusic.encEndpoint:/cgi-bin/musics.fcg}")
    private String encEndpoint;

    @Value("${qqmusic.platform}")
    private String platform;

    @Value("${qqmusic.defaultCt}")
    private int defaultCt;

    @Value("${qqmusic.defaultCv}")
    private int defaultCv;

    @Value("${qqmusic.qimei36:}")
    private String qimei36;

    @Value("${qqmusic.enableSignByDefault:false}")
    private boolean enableSignByDefault;

    public QqMusicClient(WebClient qqmusicWebClient, CredentialStore credentialStore) {
        System.out.println("[BOOT] " + BUILD_MARKER);
        this.webClient = qqmusicWebClient;
        this.credentialStore = credentialStore;
        this.signService = new SignService();
    }

    public Object call(String module, String method, Map<String, Object> params, Boolean enableSign, String cookieOverride) {
        return callWithCommon(module, method, params, Map.of(), enableSign, cookieOverride);
    }

    public Object callWithCommon(String module, String method, Map<String, Object> params, Map<String, Object> commonOverride, Boolean enableSign, String cookieOverride) {
        boolean useSign = (enableSign != null) ? enableSign : enableSignByDefault;

        Map<String, Object> comm = buildComm(commonOverride);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("module", module);
        data.put("method", method);
        data.put("param", params);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("comm", comm);
        body.put(module + "." + method, data);

        String path = useSign ? encEndpoint : endpoint;

        WebClient.RequestBodySpec spec = webClient.post()
                .uri(uriBuilder -> {
                    uriBuilder.path(path);
                    if (useSign) {
                        uriBuilder.queryParam("sign", signService.sign(body));
                    }
                    return uriBuilder.build();
                })
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_PLAIN)
                .contentType(MediaType.APPLICATION_JSON);

        String cookie = (cookieOverride != null && !cookieOverride.isBlank()) ? cookieOverride : credentialStore.getCookie();
        if (cookie != null && !cookie.isBlank()) {
            spec = spec.header("Cookie", cookie);
        }

        var cred = credentialStore.getCredential();
        if (cred != null && (cookie == null || cookie.isBlank())) {
            String built = "uin=" + cred.musicid() + "; qqmusic_key=" + cred.musickey() + "; qm_keyst=" + cred.musickey() + "; tmeLoginType=" + cred.loginType() + ";";
            spec = spec.header("Cookie", built);
        }

        return spec.bodyValue(body)
                .exchangeToMono(resp -> resp.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .map(this::parsePossiblyJson)
                )
                .block();
    }

    public Object groupCall(BatchRequest batch) {
        boolean useSign = (batch.getEnableSign() != null) ? batch.getEnableSign() : enableSignByDefault;

        Map<String, Object> comm = buildComm(Map.of());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("comm", comm);

        List<RpcRequest> reqs = batch.getRequests();
        if (reqs == null || reqs.isEmpty()) return List.of();

        Map<String, Integer> keyCounter = new HashMap<>();
        for (RpcRequest r : reqs) {
            String baseKey = r.getModule() + "." + r.getMethod();
            int c = keyCounter.getOrDefault(baseKey, 0) + 1;
            keyCounter.put(baseKey, c);
            String key = (c == 1) ? baseKey : (baseKey + "." + c);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("module", r.getModule());
            data.put("method", r.getMethod());
            data.put("param", r.getParams());
            body.put(key, data);
        }

        String path = useSign ? encEndpoint : endpoint;

        WebClient.RequestBodySpec spec = webClient.post()
                .uri(uriBuilder -> {
                    uriBuilder.path(path);
                    if (useSign) {
                        uriBuilder.queryParam("sign", signService.sign(body));
                    }
                    return uriBuilder.build();
                })
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_PLAIN)
                .contentType(MediaType.APPLICATION_JSON);

        String cookie = (batch.getCookie() != null && !batch.getCookie().isBlank()) ? batch.getCookie() : credentialStore.getCookie();
        if (cookie != null && !cookie.isBlank()) {
            spec = spec.header("Cookie", cookie);
        }

        var cred = credentialStore.getCredential();
        if (cred != null && (cookie == null || cookie.isBlank())) {
            String built = "uin=" + cred.musicid() + "; qqmusic_key=" + cred.musickey() + "; qm_keyst=" + cred.musickey() + "; tmeLoginType=" + cred.loginType() + ";";
            spec = spec.header("Cookie", built);
        }

        return spec.bodyValue(body)
                .exchangeToMono(resp -> resp.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .map(this::parsePossiblyJson)
                )
                .block();
    }

    private Object parsePossiblyJson(String text) {
        if (text == null) return null;
        String s = text.trim();
        if (s.isEmpty()) return "";

        // JSONP：callback(...)
        int lp = s.indexOf('(');
        int rp = s.lastIndexOf(')');
        if (lp > 0 && rp > lp && s.substring(0, lp).matches("[A-Za-z_$][A-Za-z0-9_$]*")) {
            s = s.substring(lp + 1, rp).trim();
        }

        if ((s.startsWith("{") && s.endsWith("}")) || (s.startsWith("[") && s.endsWith("]"))) {
            try {
                return MAPPER.readValue(s, Object.class);
            } catch (Exception ignored) {
                return text;
            }
        }
        return text;
    }

    private Map<String, Object> buildComm(Map<String, Object> override) {
        Map<String, Object> comm = new LinkedHashMap<>();
        comm.put("ct", defaultCt);
        comm.put("cv", defaultCv);
        comm.put("tmeAppID", "qqmusic");
        comm.put("format", "json");
        comm.put("inCharset", "utf-8");
        comm.put("outCharset", "utf-8");
        comm.put("uid", "3931641530");
        comm.put("platform", platform);
        if (qimei36 != null && !qimei36.isBlank()) {
            comm.put("QIMEI36", qimei36);
        }
        comm.putAll(override);
        return comm;
    }
}
