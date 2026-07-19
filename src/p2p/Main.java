package p2p;

import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {
        int peerId = 1; // default Peer 1 kalau arguments kosong

        if (args.length > 0) {
            try {
                peerId = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Argument peer ID tidak valid, menggunakan Peer 1.");
                peerId = 1;
            }
        }

        int finalPeerId = peerId;

        SwingUtilities.invokeLater(() -> {
            PeerUI ui = new PeerUI(finalPeerId);
            ui.setVisible(true);
        });
    }
}