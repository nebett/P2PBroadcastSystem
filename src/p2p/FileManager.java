package p2p;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class FileManager {

    public static File getPeerFolder(int peerId) {
        return new File("peer_files/peer" + peerId);
    }

    public static File getLocalFile(int peerId, String fileName) {
    return new File(getPeerFolder(peerId), fileName);
    }
    
    public static void createPeerFolder(int peerId) {
        File folder = getPeerFolder(peerId);

        if (!folder.exists()) {
            folder.mkdirs();
        }
    }

    public static File[] getLocalFiles(int peerId) {
        createPeerFolder(peerId);

        File folder = getPeerFolder(peerId);
        File[] files = folder.listFiles(file -> file.isFile());

        if (files == null) {
            return new File[0];
        }

        return files;
    }

    public static boolean hasFile(int peerId, String fileName) {
        File file = new File(getPeerFolder(peerId), fileName);
        return file.exists() && file.isFile();
    }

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