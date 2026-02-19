package cn.qingcheng.qqmusicapi.service;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ParamBuilder {

    public Map<String, Object> build(String key, Map<String, String> query) {
        if (key == null) return Map.of();
        return switch (key) {
            case "LYRIC" -> buildLyric(query);
            case "SONGLIST_DETAIL" -> buildSonglistDetail(query);
            case "MV_DETAIL" -> buildMvDetail(query);
            case "MV_URLS" -> buildMvUrls(query);
            default -> new HashMap<>();
        };
    }

    private Map<String, Object> buildLyric(Map<String, String> q) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("crypt", 1);
        params.put("ct", 11);
        params.put("cv", 13020508);
        params.put("lrc_t", 0);
        params.put("qrc", parseBool(q.getOrDefault("qrc", "false")));
        params.put("qrc_t", 0);
        params.put("roma", parseBool(q.getOrDefault("roma", "false")));
        params.put("roma_t", 0);
        params.put("trans", parseBool(q.getOrDefault("trans", "false")));
        params.put("trans_t", 0);
        params.put("type", 1);

        String value = firstNonBlank(q.get("value"), q.get("songId"), q.get("songMid"));
        if (value != null) {
            if (value.chars().allMatch(Character::isDigit)) {
                params.put("songId", Integer.parseInt(value));
            } else {
                params.put("songMid", value);
            }
        }
        return params;
    }

    private Map<String, Object> buildSonglistDetail(Map<String, String> q) {
        Map<String, Object> params = new LinkedHashMap<>();
        int songlistId = parseInt(q.get("songlist_id"), parseInt(q.get("id"), 0));
        int dirid = parseInt(q.get("dirid"), 0);
        int num = parseInt(q.get("num"), 10);
        int page = parseInt(q.get("page"), 1);
        boolean onlysong = parseBool(q.getOrDefault("onlysong", "false"));
        boolean tag = parseBool(q.getOrDefault("tag", "true"));
        boolean userinfo = parseBool(q.getOrDefault("userinfo", "true"));

        params.put("disstid", songlistId);
        params.put("dirid", dirid);
        params.put("tag", tag);
        params.put("song_begin", num * (page - 1));
        params.put("song_num", num);
        params.put("userinfo", userinfo);
        params.put("orderlist", true);
        params.put("onlysonglist", onlysong);
        return params;
    }

    private Map<String, Object> buildMvDetail(Map<String, String> q) {
        String vids = firstNonBlank(q.get("vids"), q.get("vid"), q.get("id"));
        List<String> list = splitList(vids);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("vidlist", list);
        return params;
    }

    private Map<String, Object> buildMvUrls(Map<String, String> q) {
        String vids = firstNonBlank(q.get("vids"), q.get("vid"), q.get("id"));
        List<String> list = splitList(vids);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("vids", list);
        params.put("request_type", 10003);
        params.put("guid", UUID.randomUUID().toString().replace("-", ""));
        params.put("videoformat", 1);
        params.put("format", 265);
        params.put("dolby", 1);
        params.put("use_new_domain", 1);
        params.put("use_ipv6", 1);
        return params;
    }

    private static List<String> splitList(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        String[] arr = csv.split(",");
        List<String> out = new ArrayList<>();
        for (String a : arr) {
            String s = a.trim();
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    private static boolean parseBool(String s) {
        if (s == null) return false;
        String v = s.trim().toLowerCase(Locale.ROOT);
        return v.equals("true") || v.equals("1") || v.equals("yes") || v.equals("y");
    }

    private static int parseInt(String s, int def) {
        try {
            if (s == null || s.isBlank()) return def;
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private static String firstNonBlank(String... vs) {
        if (vs == null) return null;
        for (String v : vs) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }
}
