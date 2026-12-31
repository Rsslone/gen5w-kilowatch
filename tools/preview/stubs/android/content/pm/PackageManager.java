package android.content.pm;
/** ccnc: the ccNC mod is installed */
public class PackageManager { public static String[] packages; public static boolean ccnc = false; public String[] getPackagesForUid(int uid) { return packages; } public PackageInfo getPackageInfo(String p, int f) { if (!ccnc && p.startsWith("dev.ccnc")) throw new IllegalArgumentException(p); return new PackageInfo(); } }
