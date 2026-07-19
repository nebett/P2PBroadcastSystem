package p2p;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class PeerServer {

    private int peerId;
    private PeerInfo currentPeer;
    private PeerUI ui;

    private ServerSocket serverSocket;
    private boolean running;

    public PeerServer(int peerId, PeerUI ui) {
        this.peerId = peerId;
        this.currentPeer = PeerConfig.getPeerById(peerId);
        this.ui = ui;
    }

    public void start() {
        Thread serverThread = new Thread(() -> {
            try {
                serverSocket = new ServerSocket(currentPeer.getPort());
                running = true;

                ui.addLogFromThread("Server socket aktif di port " + currentPeer.getPort());

                while (running) {
                    Socket clientSocket = serverSocket.accept();

                    Thread handlerThread = new Thread(() -> handleClient(clientSocket));
                    handlerThread.start();
                }

            } catch (IOException e) {
                ui.addLogFromThread("ERROR server socket: " + e.getMessage());
            }
        });

        serverThread.start();
    }

    private void handleClient(Socket socket) {
        try (
                DataInputStream input = new DataInputStream(socket.getInputStream());
                DataOutputStream output = new DataOutputStream(socket.getOutputStream())
        ) {
            String request = input.readUTF();

            if (request.startsWith("PING|")) {
                output.writeUTF("PONG|" + peerId);
                output.flush();
                return;
            }

            String[] parts = request.split("\\|", 3);

            if (parts.length == 3 && parts[0].equals("SEARCH")) {
                int requesterId = Integer.parseInt(parts[1]);
                String fileName = parts[2];

                ui.addLogFromThread("Request SEARCH dari Peer " + requesterId + ": " + fileName);

                boolean found = FileManager.hasFile(peerId, fileName);

                if (found) {
                    output.writeUTF(
                            "FOUND|" +
                                    peerId + "|" +
                                    currentPeer.getIp() + "|" +
                                    currentPeer.getPort() + "|" +
                                    fileName
                    );

                    ui.addLogFromThread("Response FOUND dikirim ke Peer " + requesterId + ": " + fileName);

                } else {
                    output.writeUTF(
                            "NOT_FOUND|" +
                                    peerId + "|" +
                                    currentPeer.getIp() + "|" +
                                    currentPeer.getPort() + "|" +
                                    fileName
                    );

                    ui.addLogFromThread("Response NOT_FOUND dikirim ke Peer " + requesterId + ": " + fileName);
                }

                output.flush();
                return;
            }

            if (parts.length == 3 && parts[0].equals("GET_FILE")) {
                int requesterId = Integer.parseInt(parts[1]);
                String fileName = parts[2];

                ui.addLogFromThread("Request DOWNLOAD dari Peer " + requesterId + ": " + fileName);

                File file = FileManager.getLocalFile(peerId, fileName);

                if (!file.exists() || !file.isFile()) {
                    output.writeUTF("FILE_NOT_FOUND|" + fileName);
                    output.flush();
                    ui.addLogFromThread("File tidak ditemukan untuk download: " + fileName);
                    return;
                }

                // ===== BAGIAN BARU: minta izin ke pemilik file dulu =====
                boolean allowed = ui.askDownloadPermission(requesterId, fileName);

                if (!allowed) {
                    output.writeUTF("PERMISSION_DENIED|" + fileName);
                    output.flush();
                    ui.addLogFromThread("Download DITOLAK untuk Peer " + requesterId + ": " + fileName);
                    return;
                }

                ui.addLogFromThread("Download DIIZINKAN untuk Peer " + requesterId + ": " + fileName);
                // ===== akhir bagian baru =====

                output.writeUTF("FILE_FOUND|" + fileName + "|" + file.length());

                try (FileInputStream fileInput = new FileInputStream(file)) {
                    byte[] buffer = new byte[4096];
                    int bytesRead;

                    while ((bytesRead = fileInput.read(buffer)) != -1) {
                        output.write(buffer, 0, bytesRead);
                    }

                    output.flush();
                }

                ui.addLogFromThread("File berhasil dikirim ke Peer " + requesterId + ": " + fileName);
                return;
            }

            output.writeUTF("ERROR|Format request tidak valid");
            output.flush();

        } catch (IOException e) {
            ui.addLogFromThread("ERROR handle client: " + e.getMessage());
        }
    }

    public void stopServer() {
        running = false;

        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException e) {
            ui.addLogFromThread("ERROR stop server: " + e.getMessage());
        }
    }
}