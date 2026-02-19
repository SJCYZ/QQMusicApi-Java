package cn.qingcheng.qqmusicapi.util;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;

public class ParamCoercion {

    public static Object coerce(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return "";

        String lower = s.toLowerCase(Locale.ROOT);
        if (lower.equals("true") || lower.equals("1") || lower.equals("yes") || lower.equals("y")) return true;
        if (lower.equals("false") || lower.equals("0") || lower.equals("no") || lower.equals("n")) return false;

        if (s.contains(",")) {
            String[] parts = s.split(",");
            List<Object> out = new ArrayList<>();
            boolean any = false;
            for (String p : parts) {
                String t = p.trim();
                if (!t.isEmpty()) {
                    out.add(coerceScalar(t));
                    any = true;
                }
            }
            if (any) return out;
        }

        return coerceScalar(s);
    }

    private static Object coerceScalar(String s) {
        if (s.matches("^-?\\d+$")) {
            try {
                long v = Long.parseLong(s);
                if (v >= Integer.MIN_VALUE && v <= Integer.MAX_VALUE) return (int) v;
                return v;
            } catch (Exception ignored) {
            }
        }

        if (s.matches("^-?\\d+\\.\\d+$")) {
            try {
                return Double.parseDouble(s);
            } catch (Exception ignored) {
            }
        }

        try {
            return OffsetDateTime.parse(s).toString();
        } catch (DateTimeParseException ignored) {
        }

        return s;
    }

    public static Map<String, Object> coerceMap(Map<String, String> query) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (var e : query.entrySet()) {
            out.put(e.getKey(), coerce(e.getValue()));
        }
        return out;
    }
}
