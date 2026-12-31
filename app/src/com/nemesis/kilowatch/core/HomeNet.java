package com.nemesis.kilowatch.core;

import java.util.List;

/**
 * Which connections the phone page answers: only ones on the home network, never the CarPlay hotspot's.
 *
 * The hotspot isn't always at 192.168.0.1 on wlan0. HMG-API 2.0 runs it beside the Wi-Fi client, on "tether" (or wlan1), at
 * 192.168.77.1 or another free address (its docs/wifi-ap2.md). So this goes by what is allowed, not by what isn't: the
 * Wi-Fi client is always wlan0, and anything not known to be the home network is refused.
 */
public final class HomeNet {
    private HomeNet() { }

    public static final String CLIENT = "wlan0";
    /** the car's own hotspot, on the client's interface */
    public static final String HOTSPOT = "192.168.0.1";

    /** the car's internal link, 192.168.0.123 with adb over the network on: no phones there, and many home networks use the same range */
    static final String INTERNAL = "eth0";

    /** one IPv4 address the head unit has: its interface, the four bytes, the length of its network's prefix */
    public static final class Net {
        final String name;
        public final byte[] ip;
        final int prefix;
        public Net(String name, byte[] ip, int prefix) { this.name = name; this.ip = ip; this.prefix = prefix; }

        @Override public String toString() { return text(ip); }

        boolean has(byte[] other) {
            int p = prefix > 0 && prefix <= 32 ? prefix : 24;   // some 4.4 builds give nonsense here
            for (int i = 0; i < 4; i++, p -= 8) {
                int mask = p >= 8 ? 0xff : p <= 0 ? 0 : 0xff << (8 - p) & 0xff;
                if (((ip[i] ^ other[i]) & mask) != 0) return false;
            }
            return true;
        }
    }

    public static String text(byte[] ip) {
        return (ip[0] & 0xff) + "." + (ip[1] & 0xff) + "." + (ip[2] & 0xff) + "." + (ip[3] & 0xff);
    }

    /** an address of ours on the home network */
    public static boolean home(Net n) { return CLIENT.equals(n.name) && n.ip.length == 4 && !HOTSPOT.equals(text(n.ip)); }

    /**
     * local: our address the phone connected to, peer: the phone's. IPv6 is refused: the hotspot has a link-local address too,
     * and nothing in it says which network it's on. A phone on the hotspot can also reach our home address (Linux answers for
     * all of its addresses on every interface), so one from any other network of ours is refused as well.
     */
    public static boolean allowed(byte[] local, byte[] peer, List<Net> ours) {
        if (local == null || peer == null || local.length != 4 || peer.length != 4) return false;
        boolean home = false;
        for (Net n : ours) {
            if (n.ip.length != 4) continue;
            if (home(n)) { if (java.util.Arrays.equals(n.ip, local)) home = true; }
            else if (!INTERNAL.equals(n.name) && n.has(peer)) return false;
        }
        return home;
    }
}
