package filehandling;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Byte-stream backup utility using FileInputStream and FileOutputStream
 * with try-with-resources (Lectures 49-54).
 */
public class ByteStreamBackupUtil {

    private static final int BUFFER_SIZE = 4096;

    /**
     * Copies a source file byte-for-byte into destinationPath and returns total bytes copied.
     */
    public long backupFile(String sourcePath, String destinationPath) throws IOException {
        if (sourcePath == null || sourcePath.trim().isEmpty()
                || destinationPath == null || destinationPath.trim().isEmpty()) {
            throw new IOException("Source and destination paths must not be empty.");
        }

        File sourceFile = new File(sourcePath.trim());
        if (!sourceFile.exists() || !sourceFile.isFile()) {
            throw new FileNotFoundException("Backup source file does not exist: " + sourceFile.getPath());
        }

        File destFile = new File(destinationPath.trim());
        File parent = destFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Failed to create backup directory: " + parent.getPath());
        }

        long totalBytes = 0L;
        byte[] buffer = new byte[BUFFER_SIZE];
        try (FileInputStream fis = new FileInputStream(sourceFile);
             FileOutputStream fos = new FileOutputStream(destFile)) {
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
                totalBytes += bytesRead;
            }
        }
        return totalBytes;
    }
}
