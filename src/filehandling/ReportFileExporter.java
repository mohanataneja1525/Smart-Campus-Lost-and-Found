package filehandling;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Exports formatted recovery/analytics reports to text files and reads them back
 * using character streams (FileWriter, FileReader) with try-with-resources.
 */
public class ReportFileExporter {

    public File exportTextReport(String reportContent, String filePath) throws IOException {
        if (reportContent == null) {
            throw new IllegalArgumentException("Report content cannot be null.");
        }
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IOException("Report output path cannot be empty.");
        }
        File outFile = new File(filePath.trim());
        File parent = outFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Could not create report directory: " + parent.getPath());
        }

        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(outFile, StandardCharsets.UTF_8))) {
            writer.write(reportContent);
        }
        return outFile;
    }

    public String readTextReport(String filePath) throws IOException {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IOException("Report input path cannot be empty.");
        }
        File inFile = new File(filePath.trim());
        if (!inFile.exists() || !inFile.isFile()) {
            throw new FileNotFoundException("Report file not found: " + inFile.getPath());
        }

        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new FileReader(inFile, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append(System.lineSeparator());
            }
        }
        return sb.toString();
    }
}
