package cn.qingcheng.qqmusicapi.controller;

import cn.qingcheng.qqmusicapi.model.BatchRequest;
import cn.qingcheng.qqmusicapi.model.Credential;
import cn.qingcheng.qqmusicapi.model.RpcRequest;
import cn.qingcheng.qqmusicapi.service.CredentialStore;
import cn.qingcheng.qqmusicapi.service.OperationRegistry;
import cn.qingcheng.qqmusicapi.service.QqMusicClient;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final QqMusicClient client;
    private final CredentialStore credentialStore;
    private final OperationRegistry registry;

    public ApiController(QqMusicClient client, CredentialStore credentialStore, OperationRegistry registry) {
        this.client = client;
        this.credentialStore = credentialStore;
        this.registry = registry;
    }

    @PostMapping("/credential")
    public ResponseEntity<?> setCredential(@Valid @RequestBody Credential credential) {
        credentialStore.setCookie(credential.getCookie());
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @GetMapping("/credential")
    public ResponseEntity<?> getCredential() {
        return ResponseEntity.ok(Map.of("cookie", credentialStore.getCookie() == null ? "" : "已设置"));
    }

    @DeleteMapping("/credential")
    public ResponseEntity<?> clearCredential() {
        credentialStore.clear();
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @PostMapping("/rpc")
    public ResponseEntity<?> rpc(@Valid @RequestBody RpcRequest req) {
        Object resp = client.call(req.getModule(), req.getMethod(), req.getParams(), req.getEnableSign(), req.getCookie());
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/batch")
    public ResponseEntity<?> batch(@Valid @RequestBody BatchRequest batch) {
        var results = new ArrayList<>();
        for (RpcRequest r : batch.getRequests()) {
            Boolean enableSign = (r.getEnableSign() != null) ? r.getEnableSign() : batch.getEnableSign();
            String cookie = (r.getCookie() != null) ? r.getCookie() : batch.getCookie();
            results.add(client.call(r.getModule(), r.getMethod(), r.getParams(), enableSign, cookie));
        }
        return ResponseEntity.ok(results);
    }

    @GetMapping("/registry")
    public ResponseEntity<?> registry() {
        return ResponseEntity.ok(registry.raw());
    }
}
