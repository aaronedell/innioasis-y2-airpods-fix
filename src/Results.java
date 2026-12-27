package local.y2.discovery;

import java.util.ArrayList;

/** Keep selection stable as names arrive. No addresses or names are written to disk. */
final class Results {
    static final class Peer {
        final String address;
        String name;
        int major = -1;
        boolean firstNameMissing, firstClassMismatch;

        Peer(String address, String name, int major) {
            this.address = address;
            firstNameMissing = name == null;
            firstClassMismatch = major != 0x400;
        }

        String label() {
            return name == null ? "Unnamed device" : name;
        }
    }

    final ArrayList<Peer> rows = new ArrayList<Peer>();

    void update(String address, String name, int major, boolean found) {
        Peer peer = null;
        for (Peer p : rows) if (p.address.equals(address)) peer = p;
        if (peer == null) {
            if (!found) return;
            peer = new Peer(address, name, major);
            rows.add(peer);
        }
        if (name != null && name.trim().length() > 0)
            peer.name = name.replaceAll("[\\p{Cntrl}\\p{Cf}]", " ").trim();
        if (major >= 0) peer.major = major;
    }
}
