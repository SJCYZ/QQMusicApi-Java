package cn.qingcheng.qqmusicapi.util;

public class GtkUtil {
    public static int calcGtk(String skey) {
        if (skey == null) return 0;
        int hash = 5381;
        for (int i = 0; i < skey.length(); i++) {
            hash += (hash << 5) + skey.charAt(i);
        }
        return hash & 0x7fffffff;
    }

    public static String extractCookieValue(String cookie, String key) {
        if (cookie == null || key == null) return null;
        String[] parts = cookie.split(";");
        for (String p : parts) {
            String s = p.trim();
            if (s.startsWith(key + "=")) {
                return s.substring((key + "=").length());
            }
        }
        return null;
    }
}
