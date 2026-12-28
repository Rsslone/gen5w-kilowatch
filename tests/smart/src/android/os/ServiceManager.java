package android.os;

/** Only the car's mode service is there (com.hkmc.mode.IModeManager, a stand-in). */
public class ServiceManager {
    public static IBinder getService(String name) {
        if (!name.equals("com.hkmc.micom.mode")) throw new IllegalStateException("not in this test: " + name);
        return MODE;
    }
    private static final IBinder MODE = new Binder();
}
