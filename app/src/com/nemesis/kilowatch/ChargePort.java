package com.nemesis.kilowatch;

import android.content.Context;
import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;

import java.lang.reflect.Field;

/**
 * Opens the charge port door from the Charging page (notes/vehicle-commands.md, "Charge port
 * door"), only in Park and only with "Let Kilowatch change charge settings" on.
 *
 * - Park: the system service's getGearPStatus() (com.hkmc.micom.ISystemService, transaction
 *   0x24; 1 = P), a plain getter. Read with every sample as MICOM_GEAR_P.
 * - Close (2026-12-21): requestChargeLockDoor(true), the command the car's own telematics app
 *   sends for the phone app's remote "charge door lock" (EV_RemoteControlChargeDoorMgr, "Request
 *   ChareDoor Lock"; false is its "Unlock"). Only in Park, not plugged in, with the door reading
 *   open (notes/vehicle-commands.md).
 * - Open: the body control service's requestChargeLockDoor(false) (com.hkmc.bcm.IBCMService,
 *   transaction 0x54). In the stock automotive-service (BCMService) false sends the charging
 *   door module's open command (HU_CDMOpenCmd, value 1) to the MICOM; true would send 2,
 *   which Kilowatch never sends. No caller check. As eclipseempire/hkmc-chargeport-button
 *   does it (MIT; confirmed opening the door on a US Ioniq 5, 260507), there as root.
 * - The door's state: a listener for the body control service's charging-door status
 *   (IBCMListener.onCDMChanged(type, open/close state, warning)), registered once; the service
 *   sends its cached values on registering, then each change. Kept as BCM_CDM_TYPE,
 *   BCM_CDM_STATE and BCM_CDM_WARN in the raw signals (what the numbers mean: TO CHECK). The
 *   car has a second source for the same door (onSBCMChanged, the same three): its telematics
 *   app takes either for the one "charge port" it reports. An Ioniq 6 never fills the first
 *   (255 all along), so close was never offered there (2026-12-28). Whichever says 1 or 2
 *   counts (Decoder.door); the second as it came is BCM_SBCM_STATE. The
 *   listener ignores every other call the service makes to it (it is sent all of them), but
 *   answers each as the service expects (CarReply).
 */
final class ChargePort {
    private ChargePort() {}

    static final String GEAR_P = "MICOM_GEAR_P", TYPE = "BCM_CDM_TYPE", STATE = "BCM_CDM_STATE", WARN = "BCM_CDM_WARN", SECOND = "BCM_SBCM_STATE";

    private static Object sys;
    private static volatile Object bcm;
    private static volatile Integer type, state, warn;   // of the source that says something
    private static final Integer[][] said = new Integer[2][];    // the two as they came: {type, state, warning}
    private static volatile long changed, tried;
    private static volatile boolean listening;
    private static Object token;
    static volatile String error;

    /** for HevSource.flag: one of the names above, or null if not known */
    static Integer value(String name) {
        if (GEAR_P.equals(name)) return park();
        listen();
        if (TYPE.equals(name)) return type;
        if (STATE.equals(name)) return state;
        if (WARN.equals(name)) return warn;
        if (SECOND.equals(name)) { Integer[] b = said[1]; return b == null ? null : b[1]; }
        return null;
    }

    static boolean isOurs(String name) {
        return GEAR_P.equals(name) || TYPE.equals(name) || STATE.equals(name) || WARN.equals(name) || SECOND.equals(name);
    }

    /** 1 in Park, 0 not, null if not readable */
    static synchronized Integer park() {
        try {
            if (sys == null) {
                Object b = service("SYSTEM_SERVICE");
                if (b == null) return null;
                sys = Class.forName("com.hkmc.micom.ISystemService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            }
            int v = (Integer) Class.forName("com.hkmc.micom.ISystemService").getMethod("getGearPStatus").invoke(sys);
            return v == 1 ? 1 : 0;
        } catch (Throwable t) {
            error = "gear: " + HevSource.root(t);
            sys = null;
            return null;
        }
    }

    /** the car's speed, whole km/h (the system service's getVehicleSpeed, a plain getter), for core/Style; null if not readable */
    static synchronized Integer speed() {
        if (sys == null && park() == null) return null;
        try {
            return (Integer) Class.forName("com.hkmc.micom.ISystemService").getMethod("getVehicleSpeed").invoke(sys);
        } catch (Throwable t) {
            speedError = HevSource.root(t);
            return null;   // the gear reading finds out if the service is gone
        }
    }
    static volatile String speedError;

    /** one open at a time (button and star keys); not the class lock, which park() takes with every reading */
    private static final Object OPEN = new Object();

    /** the door's state as the body control service reports it: the car's telematics app reads 2 LOCK, 1 UNLOCK */
    static final int DOOR_OPEN = 1, DOOR_CLOSED = 2;

    /**
     * Asks the car to open the charge port door. Returns what to show: sent (and whether the
     * door's state changed within 4 s), or why not. Waits up to 4 s, so never on the main thread.
     * It used to hold the class lock for that wait, so the reading loop's park() (on the main
     * thread) waited too and the screen froze for up to 4 s after a tap.
     */
    static String open(Context c) {
        synchronized (OPEN) { return send(c, false); }
    }

    /** as the car last reported the door: DOOR_OPEN, DOOR_CLOSED, or null */
    static Integer door() { return state; }

    /**
     * The star key's action: closes the door while the car reports it open and nothing is plugged
     * in, otherwise opens it. Each with its own checks (Park, changes allowed; close also unplugged
     * and reading open), as the button under the car.
     */
    static String toggle(Context c) {
        Integer now = state;
        com.nemesis.kilowatch.core.Snapshot last = Monitor.latest;
        boolean close = now != null && now == DOOR_OPEN && last != null && !last.plugged;
        return close ? close(c) : open(c);
    }

    /** closes the door: only in Park, not plugged in, and while the car reports it open */
    static String close(Context c) {
        synchronized (OPEN) { return send(c, true); }
    }

    private static String send(Context c, boolean close) {
        String what = close ? "close" : "open";
        if (!CarWriter.allowed(c)) return "Changing settings is switched off: switch it on in Settings.";
        Integer p = park();
        if (p == null) return "Can't read the gear: nothing sent.";
        if (p != 1) return "Put the car in Park first.";
        Integer before = state;
        if (close) {
            com.nemesis.kilowatch.core.Snapshot last = Monitor.latest;
            if (last == null || last.plugged) return "Unplug the charger first: nothing sent.";
            if (before == null || before != DOOR_OPEN) return "The car doesn't report the door open: nothing sent.";
        }
        long since = changed;
        asked = System.currentTimeMillis(); askedBy = c.getApplicationContext();
        try {
            Object bcm = ChargePort.bcm;
            if (bcm == null) {
                Object b = service("BCM_SERVICE");
                if (b == null) return "The body control service isn't answering: nothing sent.";
                bcm = ChargePort.bcm = Class.forName("com.hkmc.bcm.IBCMService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            }
            Class.forName("com.hkmc.bcm.IBCMService").getMethod("requestChargeLockDoor", boolean.class).invoke(bcm, close);
        } catch (Throwable t) {
            bcm = null;
            CarWriter.log(c, "charge port: " + what + " failed: " + HevSource.root(t));
            return "Couldn't send it: " + HevSource.root(t);
        }
        CarWriter.log(c, "charge port: " + what + " sent (door state before " + before + ")");
        for (int i = 0; i < 20 && changed == since; i++) {
            try { Thread.sleep(200); } catch (InterruptedException e) { break; }
        }
        if (changed != since) {
            askedBy = null;
            CarWriter.log(c, "charge port: door state " + before + " -> " + state + " (warning " + warn + ")");
            Integer now = state;
            if (now != null && now == (close ? DOOR_CLOSED : DOOR_OPEN)) return close ? "The charge port is closed." : "The charge port is open.";
            return "Sent. The car reports the door changed.";
        }
        // nothing heard yet: it can take longer than this, or the car didn't do it (an EV6 owner, 2026-12-28: "didn't do anything", and this said it should open)
        return close ? "Sent. If the port didn't close, check that nothing is in its way." : "Sent. If the port didn't open, unlock the car's doors and try again.";
    }

    /** the charging-door status listener, registered once (again every 10 min if that failed) */
    private static void listen() {
        long now = System.currentTimeMillis();
        if (listening || now - tried < 600000) return;
        tried = now;
        new Thread(new Runnable() { public void run() { register(); } }, "kilowatch-chargeport").start();
    }

    private static void register() {
        try {
            Object b = service("BCM_SERVICE");
            if (b == null) { error = "body control service not running"; return; }
            Object svc = Class.forName("com.hkmc.bcm.IBCMService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            Class<?> lItf = Class.forName("com.hkmc.bcm.IBCMListener");
            Class<?> lStub = Class.forName("com.hkmc.bcm.IBCMListener$Stub");
            String desc = (String) field(lStub, "DESCRIPTOR");
            int code = (Integer) field(lStub, "TRANSACTION_onCDMChanged"), second = -1;
            try { second = (Integer) field(lStub, "TRANSACTION_onSBCMChanged"); } catch (NoSuchFieldException e) { /* a firmware without it */ }
            Object proxy = lStub.getMethod("asInterface", IBinder.class).invoke(null, new DoorListener(desc, code, second));
            token = new Binder();
            Class.forName("com.hkmc.bcm.IBCMService").getMethod("registerBCMListener", lItf, IBinder.class).invoke(svc, proxy, token);
            listening = true;
            ((IBinder) b).linkToDeath(new IBinder.DeathRecipient() {
                public void binderDied() { listening = false; tried = 0; }
            }, 0);
        } catch (Throwable t) {
            error = "charge port door status: " + HevSource.root(t);
        }
    }

    /** onCDMChanged and onSBCMChanged only: (type, open/close state, warning); every other call is answered and ignored */
    private static final class DoorListener extends Binder {
        private final String desc;
        private final int code, second;

        DoorListener(String desc, int code, int second) {
            this.desc = desc;
            this.code = code;
            this.second = second;
            attachInterface(null, desc);
        }

        @Override
        protected boolean onTransact(int c, Parcel data, Parcel reply, int flags) throws android.os.RemoteException {
            if (c == INTERFACE_TRANSACTION) return super.onTransact(c, data, reply, flags);
            if (c == code || c == second) {
                try {
                    data.enforceInterface(desc);
                    int t = data.readInt(), s = data.readInt(), w = data.readInt();
                    heard(c == code ? 0 : 1, t, s, w);
                } catch (Throwable e) {
                    error = "charge port door status: " + HevSource.root(e);
                }
            }
            CarReply.answer(data, reply);
            return true;
        }
    }

    private static volatile long asked;
    private static volatile Context askedBy;   // a request whose answer hasn't been logged

    /** the door moved after send() stopped waiting: for the log, so that a report shows whether the car did it. Not on the car's thread */
    private static void late(final Integer was, final Integer now) {
        final Context c = askedBy;
        if (c == null) return;
        final long after = System.currentTimeMillis() - asked;
        if (after < 4200) return;   // send() is still waiting and logs it
        askedBy = null;
        if (after > 30000) return;
        new Thread(new Runnable() { public void run() { CarWriter.log(c, "charge port: door state " + was + " -> " + now + ", " + after / 1000 + " s after"); } }, "kilowatch-port-log").start();
    }

    /** one of the two sources said something. Its own lock, not the class's: the car's service waits for this, and park() holds that one while it waits for the car */
    static void heard(int source, int t, int s, int w) {
        synchronized (said) {
            said[source] = new Integer[] { t, s, w };
            Integer[] a = said[0], b = said[1], now = com.nemesis.kilowatch.core.Decoder.door(a == null ? null : a[1], b == null ? null : b[1]) == 1 ? b : a;
            if (now == null) return;
            Integer old = state;
            type = now[0]; state = now[1]; warn = now[2];
            if (old == null || !old.equals(now[1])) { changed = System.currentTimeMillis(); late(old, now[1]); }
        }
    }

    private static Object service(String field) throws Exception {
        String name = (String) Class.forName("com.hkmc.Service").getField(field).get(null);
        return Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, name);
    }

    private static Object field(Class<?> c, String name) throws Exception {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(null);
    }
}
