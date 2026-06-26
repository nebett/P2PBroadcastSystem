package p2p;

import java.util.ArrayList;
import java.util.List;

public class PeerConfig {

    public static List<PeerInfo> getAllPeers() {
        List<PeerInfo> peers = new ArrayList<>();

        // Mode testing di 1 laptop
        peers.add(new PeerInfo(1, "127.0.0.1", 5001));
        peers.add(new PeerInfo(2, "127.0.0.1", 5002));
        peers.add(new PeerInfo(3, "127.0.0.1", 5003));
        peers.add(new PeerInfo(4, "127.0.0.1", 5004));
        peers.add(new PeerInfo(5, "127.0.0.1", 5005));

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