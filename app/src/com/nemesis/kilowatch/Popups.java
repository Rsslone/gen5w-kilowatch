package com.nemesis.kilowatch;

import android.content.Context;
import android.graphics.PixelFormat;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;

import java.lang.reflect.Method;

/** One non-focusable card over the current app. All window operations run on the main thread. */
final class Popups implements Runnable {
    static final int NOTICE = 1, FULL = 2, REMINDER = 3;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static Popups current;
    private final Context context;
    private final WindowManager windows;
    private final DashView card;
    private final long started = SystemClock.uptimeMillis();
    private long expires, refresh;
    private boolean extended;
    private String last;
    private AudioTrack sound;
    private Object modes, listener;
    private Method unregister, rearView;
    private volatile boolean blocked;

    private Popups(Context c, int kind) {
        context = c.getApplicationContext();
        windows = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (!Monitor.fast) CcncLook.show(context);
        card = new DashView(context);
        card.hover = kind;
        card.tonightOpen = kind == 2;
        card.dismissHover = new Runnable() { public void run() { dismiss(); } };
        expires = started + (kind == FULL ? 30000 : 5000);
    }

    static void show(Context c, int kind) {
        if (kind < NOTICE || kind > REMINDER || current != null && current.card.hover == REMINDER && kind != REMINDER) return;
        close();
        try {
            current = new Popups(c, kind);
            current.open();
        } catch (Throwable e) {
            close();
            CarWriter.log(c, "Popup unavailable: " + HevSource.root(e));
        }
    }

    static void close() { if (current != null) current.dismiss(); }

    static boolean camera() {
        try { return StarKey.rearView(); }
        catch (Throwable ignored) { return false; } // ordinary activity launches still work on other firmware
    }

    // The camera may also open manually in Park. Subscribe before reading its state.
    // Use the firmware's own Stub to marshal the listener instead of hardcoding transaction numbers.
    private void watchCamera() throws Exception {
        Object binder = Class.forName("android.os.ServiceManager").getMethod("getService", String.class)
            .invoke(null, "com.hkmc.micom.mode");
        Class<?> api = Class.forName("com.hkmc.mode.IModeManager");
        modes = Class.forName(api.getName() + "$Stub").getMethod("asInterface", IBinder.class).invoke(null, binder);
        rearView = api.getMethod("isRearViewOn");
        final String name = "com.hkmc.mode.IRearViewStatusListener";
        Class<?> type = Class.forName(name), stub = Class.forName(name + "$Stub");
        java.lang.reflect.Field field = stub.getDeclaredField("TRANSACTION_onRearViewStatusChanged");
        field.setAccessible(true);
        final int changed = field.getInt(null);
        Binder callback = new Binder() {
            @Override protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
                if (code == INTERFACE_TRANSACTION) { if (reply != null) reply.writeString(name); return true; }
                data.enforceInterface(name);
                if (code == changed && data.readInt() != 0) {
                    blocked = true;
                    main.postAtFrontOfQueue(card.dismissHover);
                }
                if (reply != null) reply.writeNoException();
                return true;
            }
        };
        listener = stub.getMethod("asInterface", IBinder.class).invoke(null, callback);
        unregister = api.getMethod("unregisterRearViewStatusListener", type);
        api.getMethod("registerRearViewStatusListener", type).invoke(modes, listener);
    }

    private boolean safe() throws Exception {
        return !blocked && Boolean.FALSE.equals(rearView.invoke(modes)) && Monitor.screenOn(context)
            && Integer.valueOf(1).equals(ChargePort.park());
    }

    private void open() throws Exception {
        watchCamera();
        if (!safe()) { dismiss(); return; }
        boolean full = card.hover == Popups.FULL;
        DisplayMetrics d = new DisplayMetrics();
        windows.getDefaultDisplay().getMetrics(d);
        float scale = Math.min(d.widthPixels / 1920f, d.heightPixels / 720f);
        WindowManager.LayoutParams w = new WindowManager.LayoutParams(
            Math.round((full ? 1360 : 1120) * scale), Math.round((full ? 680 : 200) * scale),
            WindowManager.LayoutParams.TYPE_PHONE, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        w.gravity = full ? Gravity.CENTER : Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        if (!full) w.y = Math.round(110 * scale);
        last = card.updateHover();
        if (!safe()) { dismiss(); return; }
        windows.addView(card, w);
        if (card.hover == Popups.REMINDER && context.getSharedPreferences("settings", 0).getBoolean("reminderTone", false)) {
            try { play(); } catch (RuntimeException e) { CarWriter.log(context, "Reminder tone: " + HevSource.root(e)); }
        }
        main.post(this);
    }

    @Override public void run() {
        if (current != this) return;
        try {
            long now = SystemClock.uptimeMillis();
            if (!safe() || Monitor.latest == null || Monitor.latest.asleep || card.hover == Popups.REMINDER && Monitor.latest.plugged) {
                dismiss(); return;
            }
            if (card.hover == Popups.REMINDER) {
                long ms = now - started;
                boolean pulse = ms < 350 || ms >= 1270 && ms < 1620;
                if (pulse != card.pulse) { card.pulse = pulse; card.invalidate(); }
            } else if (now >= refresh) {
                refresh = now + 500;
                String next = card.updateHover();
                if (!extended && !next.equals(last)) {
                    expires = now + (card.hover == Popups.FULL ? 30000 : 5000);
                    extended = true;
                }
                last = next;
                card.invalidate();
            }
            if (now >= expires + 350) { dismiss(); return; }
            card.setAlpha(Math.min(1f, (expires + 350 - now) / 350f));
            main.postDelayed(this, now >= expires ? 32 : 150);
        } catch (Throwable e) { dismiss(); CarWriter.log(context, "Popup stopped: " + HevSource.root(e)); }
    }

    // Lane's Double pattern, twice with a second of silence. Never change the owner's volume.
    private void play() {
        final int hz = 44100, len = 3969;
        short[] pcm = new short[hz + 6 * len];
        for (int start : new int[] {0, 2 * len, hz + 3 * len, hz + 5 * len})
            for (int i = 0; i < len; i++)
                pcm[start + i] = (short) (8100 * Math.sin(i * 2000 * Math.PI / hz)
                    * Math.min(1, Math.min(i, len - 1 - i) / 352.0));
        sound = new AudioTrack(12, hz, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
            pcm.length * 2, AudioTrack.MODE_STATIC);
        if (sound.write(pcm, 0, pcm.length) == pcm.length && !blocked) sound.play();
    }

    private void dismiss() {
        if (current != this) return;
        current = null;
        main.removeCallbacks(this);
        try { windows.removeViewImmediate(card); } catch (RuntimeException ignored) { }
        if (sound != null) sound.release();
        try { if (unregister != null) unregister.invoke(modes, listener); } catch (Exception ignored) { }
    }
}
