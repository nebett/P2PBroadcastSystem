package p2p;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Mengelola penyimpanan file LOKAL milik tiap peer.
 *
 * Konsep pentingnya: di P2P tidak terstruktur, TIDAK ADA sinkronisasi file
 * antar peer. Setiap peer punya folder sendiri (peer_files/peerX) dan hanya
 * bertanggung jawab atas file yang ada di foldernya sendiri. Kalau peer lain
 * mau tahu isi folder ini, mereka harus request lewat jaringan (SEARCH),
 * bukan lewat akses langsung ke file system.
 */
public class FileManager {

    /**
     * Mengembalikan path folder lokal milik satu peer, format: peer_files/peerX
     */
    public static File getPeerFolder(int peerId) {
        return new File("peer_files/peer" + peerId);
    }

    /**
     * Mengembalikan objek File untuk sebuah nama file di dalam folder peer tertentu.
     * Belum tentu file-nya benar-benar ada, hanya representasi path saja.
     */
    public static File getLocalFile(int peerId, String fileName) {
    return new File(getPeerFolder(peerId), fileName);
    }

    /**
     * Membuat folder lokal peer kalau belum ada (misalnya pertama kali
     * aplikasi dijalankan untuk peer tersebut).
     */
    public static void createPeerFolder(int peerId) {
        File folder = getPeerFolder(peerId);

        if (!folder.exists()) {
            folder.mkdirs();
        }
    }

    /**
     * Mengambil daftar semua file yang ada di folder lokal peer.
     * Dipakai untuk menampilkan tabel "File Lokal" di tab Upload.
     */
    public static File[] getLocalFiles(int peerId) {
        createPeerFolder(peerId);

        File folder = getPeerFolder(peerId);
        File[] files = folder.listFiles(file -> file.isFile());

        if (files == null) {
            return new File[0];
        }

        return files;
    }

    /**
     * Mengecek apakah sebuah file ada di folder lokal peer tertentu.
     * Ini yang dipanggil PeerServer saat menerima request SEARCH dari peer lain,
     * untuk menentukan balasan FOUND atau NOT_FOUND.
     */
    public static boolean hasFile(int peerId, String fileName) {
        File file = new File(getPeerFolder(peerId), fileName);
        return file.exists() && file.isFile();
    }

    /**
     * Menyalin file yang dipilih user (lewat JFileChooser) ke folder lokal peer.
     * Ini adalah implementasi fitur "Write": file baru cukup disimpan lokal,
     * TIDAK perlu memberi tahu / sinkronisasi ke peer lain, sesuai spesifikasi
     * P2P tidak terstruktur.
     */
    public static File saveToLocal(int peerId, File sourceFile) throws IOException {
        createPeerFolder(peerId);

        File destinationFile = new File(getPeerFolder(peerId), sourceFile.getName());

        Files.copy(
                sourceFile.toPath(),
                destinationFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING
        );

        return destinationFile;
    }

    /**
     * Mengubah ukuran file dari byte menjadi format yang mudah dibaca manusia
     * (B / KB / MB / GB). Murni fungsi tampilan (formatting), tidak ada logika jaringan.
     */
    public static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }

        double kb = bytes / 1024.0;

        if (kb < 1024) {
            return String.format("%.1f KB", kb);
        }

        double mb = kb / 1024.0;

        if (mb < 1024) {
            return String.format("%.1f MB", mb);
        }

        double gb = mb / 1024.0;
        return String.format("%.1f GB", gb);
    }
}
