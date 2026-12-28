package com.hkmc.mode;

import android.os.IBinder;
import android.os.SystemProperties;

/** The car's mode service as its firmware reads (260903): a key's action is a property and a copy, and the copy wins at every start. */
public interface IModeManager {
    boolean setCustomKey(String action);
    boolean setKey(int which, String action);
    String getCustomKeyAction();

    abstract class Stub {
        public static final java.util.Map<String, String> SAVED = new java.util.concurrent.ConcurrentHashMap<>();
        private static final String HEAD = "persist.sys.key.custom", WHEEL = "persist.sys.key.swrccustom";
        static final String HEAD_NONE = "com.mobis.intent.action.CUSTOM_SHORTCUT", WHEEL_NONE = "com.mobis.intent.action.SWRC_CUSTOM_SHORTCUT";

        private static boolean set(String p, String a) { SystemProperties.P.put(p, a); SAVED.put(p, a); return true; }

        /** the head unit starts (ModeKeyDispatcher.restoreCustomKeyCode, restoreSwrcCustomKeyCode) */
        public static void restart() {
            set(HEAD, SAVED.containsKey(HEAD) ? SAVED.get(HEAD) : HEAD_NONE);
            set(WHEEL, SAVED.containsKey(WHEEL) ? SAVED.get(WHEEL) : WHEEL_NONE);
        }

        public static IModeManager asInterface(IBinder b) {
            return new IModeManager() {
                public boolean setCustomKey(String a) { return set(HEAD, a); }
                public boolean setKey(int which, String a) { return which == 3 ? set(HEAD, a) : which == 5 && set(WHEEL, a); }
                public String getCustomKeyAction() { return SystemProperties.get(HEAD, HEAD_NONE); }
            };
        }
    }
}
