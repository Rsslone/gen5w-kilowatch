package android.os;

public class SystemProperties {
    public static final java.util.Map<String, String> P = new java.util.concurrent.ConcurrentHashMap<>();
    public static String get(String k, String def) { String v = P.get(k); return v == null || v.isEmpty() ? def : v; }
}
