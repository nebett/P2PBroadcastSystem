package p2p;

import java.util.ArrayList;
import java.util.List;

public class PeerConfig {

    public static List<PeerInfo> getAllPeers() {
        List<PeerInfo> peers = new ArrayList<>();

        // Mode testing di 1 laptop
        peers.add(new PeerInfo(1, "10.164.43.181", 5001));
        peers.add(new PeerInfo(2, "10.164.43.113", 5002));
        peers.add(new PeerInfo(3, "10.164.43.73", 5003));
        peers.add(new PeerInfo(4, "10.164.43.130", 5004));
        peers.add(new PeerInfo(5, "10.164.43.175", 5005));

        return peers;
    }

    public static PeerInfo getPeerById(int id) {
        for (PeerInfo peer : getAllPeers()) {
            if (peer.getId() == id) {
                return peer;
            }
        }
        return null;
    }
}