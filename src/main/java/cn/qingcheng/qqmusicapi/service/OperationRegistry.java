package cn.qingcheng.qqmusicapi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;

@Service
public class OperationRegistry {

    public static final String BUILD_MARKER = "OperationRegistry@2026-02-19T20-58";

    public static class Operation {
        public String remoteModule;
        public String remoteMethod;
        public String localHandler;
    }

    private final Map<String, Map<String, Operation>> registry;

    public OperationRegistry() {
        System.out.println("[BOOT] " + BUILD_MARKER);
        try {
            ObjectMapper mapper = new ObjectMapper();
            var res = new ClassPathResource("operations.json");
            @SuppressWarnings("unchecked")
            Map<String, Map<String, Map<String, Object>>> raw = mapper.readValue(res.getInputStream(), Map.class);

            Map<String, Map<String, Operation>> tmp = new HashMap<>();
            for (var e : raw.entrySet()) {
                Map<String, Operation> mm = new HashMap<>();
                for (var f : e.getValue().entrySet()) {
                    Operation op = new Operation();
                    op.remoteModule = Objects.toString(f.getValue().get("remoteModule"), "");
                    op.remoteMethod = Objects.toString(f.getValue().get("remoteMethod"), "");
                    op.localHandler = Objects.toString(f.getValue().get("localHandler"), "");
                    mm.put(f.getKey(), op);
                }
                tmp.put(e.getKey(), mm);
            }
            this.registry = tmp;
        } catch (IOException e) {
            throw new RuntimeException("加载 operations.json 失败", e);
        }
    }

    public Optional<Operation> find(String module, String func) {
        if (module == null || func == null) return Optional.empty();
        var m = registry.get(module);
        if (m == null) return Optional.empty();
        return Optional.ofNullable(m.get(func));
    }
    public Map<String, Object> raw() {
        Map<String, Object> out = new TreeMap<>();
        for (var e : registry.entrySet()) {
            Map<String, Object> mm = new TreeMap<>();
            for (var f : e.getValue().entrySet()) {
                Operation op = f.getValue();
                Map<String, Object> one = new LinkedHashMap<>();
                if (!op.remoteModule.isBlank()) one.put("remoteModule", op.remoteModule);
                if (!op.remoteMethod.isBlank()) one.put("remoteMethod", op.remoteMethod);
                if (!op.localHandler.isBlank()) one.put("localHandler", op.localHandler);
                mm.put(f.getKey(), one);
            }
            out.put(e.getKey(), mm);
        }
        return out;
    }

    public int size() {
        int n = 0;
        for (var m : registry.values()) n += m.size();
        return n;
    }
}
