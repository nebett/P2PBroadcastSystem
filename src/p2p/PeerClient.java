package p2p;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import javax.swing.JOptionPane;

public class PeerClient {

    public static boolean isPeerOnline(PeerInfo targetPeer) {
        try (Socket socket = new Socket()) {
            socket.connect(
                    new InetSocketAddress(targetPeer.getIp(), targetPeer.getPort()),
                    700
            );

            DataOutputStream output = new DataOutputStream(socket.getOutputStream());
            DataInputStream input = new DataInputStream(socket.getInputStream());

            output.writeUTF("PING|0");
            output.flush();

            String response = input.readUTF();

            return response != null && response.startsWith("PONG|");

        } catch (IOException e) {
            return false;
        }
    }

    public static void broadcastSearch(int requesterId, String fileName, PeerUI ui) {
        for (PeerInfo targetPeer : PeerConfig.getAllPeers()) {

            if (targetPeer.getId() == requesterId) {
                continue;
            }

            ui.addLogFromThread(
                    "Mengirim SEARCH ke Peer " +
                            targetPeer.getId() +
                            " (" + targetPeer.getAddress() + ")"
            );

            try (Socket socket = new Socket()) {
                socket.connect(
                        new InetSocketAddress(targetPeer.getIp(), targetPeer.getPort()),
                        2000
                );

                DataOutputStream output = new DataOutputStream(socket.getOutputStream());
                DataInputStream input = new DataInputStream(socket.getInputStream());

                output.writeUTF("SEARCH|" + requesterId + "|" + fileName);
                output.flush();

                String response = input.readUTF();

                if (response != null) {
                    processSearchResponse(response, fileName, ui);
                }

            } catch (IOException e) {
                ui.addLogFromThread("Peer " + targetPeer.getId() + " tidak merespons / offline.");

                ui.addSearchResultFromThread(
                        fileName,
                        "Peer " + targetPeer.getId(),
                        targetPeer.getAddress(),
                        "Offline"
                );
            }
        }
    }

    private static void processSearchResponse(String response, String searchedFile, PeerUI ui) {
        String[] parts = response.split("\\|", 5);

        if (parts.length < 5) {
            ui.addLogFromThread("Response tidak valid: " + response);
            return;
        }

        String status = parts[0];
        String ownerId = parts[1];
        String ip = parts[2];
        String port = parts[3];
        String fileName = parts[4];

        String owner = "Peer " + ownerId;
        String address = ip + ":" + port;

        if (status.equals("FOUND")) {
            ui.addLogFromThread(owner + " merespons FOUND: " + fileName);

            ui.addSearchResultFromThread(
                    fileName,
                    owner,
                    address,
                    "Tersedia"
            );

        } else if (status.equals("NOT_FOUND")) {
            ui.addLogFromThread(owner + " merespons NOT_FOUND: " + searchedFile);

            ui.addSearchResultFromThread(
                    searchedFile,
                    owner,
                    address,
                    "Tidak Ada"
            );
        }
    }

    public static boolean downloadFile(int requesterId, String fileName, String ownerAddress, PeerUI ui) {
        String[] addressParts = ownerAddress.split(":");

        if (addressParts.length != 2) {
            ui.addLogFromThread("Alamat peer tidak valid: " + ownerAddress);
            return false;
        }

        String ip = addressParts[0];
        int port = Integer.parseInt(addressParts[1]);

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(ip, port), 3000);

            DataOutputStream output = new DataOutputStream(socket.getOutputStream());
            DataInputStream input = new DataInputStream(socket.getInputStream());

            output.writeUTF("GET_FILE|" + requesterId + "|" + fileName);
            output.flush();

            String header = input.readUTF();

            if (header.startsWith("FILE_NOT_FOUND")) {
                ui.addLogFromThread("Download gagal. File tidak ditemukan di peer tujuan: " + fileName);
                return false;
            }

            if (header.startsWith("PERMISSION_DENIED")) {
                ui.addLogFromThread("Download ditolak oleh pemilik file: " + fileName);
                JOptionPane.showMessageDialog(
                        ui,
                        "Permintaan download ditolak oleh pemilik file.",
                        "Download Ditolak",
                        JOptionPane.WARNING_MESSAGE
                );
                return false;
            }

            String[] headerParts = header.split("\\|", 3);

            if (headerParts.length != 3 || !headerParts[0].equals("FILE_FOUND")) {
                ui.addLogFromThread("Response download tidak valid: " + header);
                return false;
            }

            long fileSize = Long.parseLong(headerParts[2]);

            FileManager.createPeerFolder(requesterId);
            File destinationFile = FileManager.getLocalFile(requesterId, fileName);

            try (FileOutputStream fileOutput = new FileOutputStream(destinationFile)) {
                byte[] buffer = new byte[4096];
                long totalRead = 0;

                while (totalRead < fileSize) {
                    int bytesToRead = (int) Math.min(buffer.length, fileSize - totalRead);
                    int bytesRead = input.read(buffer, 0, bytesToRead);

                    if (bytesRead == -1) {
                        break;
                    }

                    fileOutput.write(buffer, 0, bytesRead);
                    totalRead += bytesRead;
                }

                fileOutput.flush();

                if (totalRead == fileSize) {
                    ui.addLogFromThread("Download berhasil: " + fileName);
                    ui.addLogFromThread("File tersimpan di: " + destinationFile.getAbsolutePath());
                    return true;
                } else {
                    ui.addLogFromThread("Download tidak lengkap: " + fileName);
                    return false;
                }
            }

        } catch (IOException e) {
            ui.addLogFromThread("ERROR download file: " + e.getMessage());
            return false;
        }
    }
}