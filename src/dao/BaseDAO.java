package dao;

import exceptions.StorageException;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared Core Java file-persistence helper for DAO classes.
 * Stores records in local UTF-8 text files using ArrayList and try-with-resources,
 * replacing JDBC/MySQL without external libraries.
 */
public abstract class BaseDAO {

    public static final String DEFAULT_STORE_DIR = "data/store";
    private static final String DELIM = "|";

    protected final File storageFile;

    protected BaseDAO(String storageDir, String fileName) {
        String dir = (storageDir == null || storageDir.trim().isEmpty())
                ? DEFAULT_STORE_DIR
                : storageDir.trim();
        this.storageFile = new File(dir, fileName);
    }

    protected List<String> readAllLines() throws StorageException {
        List<String> lines = new ArrayList<>();
        if (!storageFile.exists()) {
            return lines;
        }
        try (BufferedReader reader = new BufferedReader(
                new FileReader(storageFile, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    lines.add(line);
                }
            }
            return lines;
        } catch (IOException e) {
            throw new StorageException("Failed reading storage file " + storageFile.getPath(), e);
        }
    }

    protected void writeAllLines(List<String> lines) throws StorageException {
        File parent = storageFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new StorageException("Failed creating storage directory: " + parent.getPath());
        }
        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(storageFile, StandardCharsets.UTF_8, false))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new StorageException("Failed writing storage file " + storageFile.getPath(), e);
        }
    }

    protected String joinCells(String... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(DELIM);
            }
            sb.append(escapeCell(values[i]));
        }
        return sb.toString();
    }

    protected List<String> splitCells(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean escaping = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (escaping) {
                if (ch == 'n') {
                    current.append('\n');
                } else if (ch == 'r') {
                    current.append('\r');
                } else {
                    current.append(ch);
                }
                escaping = false;
            } else if (ch == '\\') {
                escaping = true;
            } else if (ch == '|') {
                cells.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        cells.add(current.toString());
        return cells;
    }

    private String escapeCell(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (ch == '\\') {
                sb.append("\\\\");
            } else if (ch == '|') {
                sb.append("\\|");
            } else if (ch == '\n') {
                sb.append("\\n");
            } else if (ch == '\r') {
                sb.append("\\r");
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    protected String nullableString(String value) {
        return value == null ? "" : value;
    }

    protected String emptyToNull(String value) {
        return (value == null || value.isEmpty()) ? null : value;
    }

    protected Integer parseNullableInt(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return Integer.valueOf(value.trim());
    }

    protected LocalDate parseDate(String value) {
        return (value == null || value.trim().isEmpty()) ? null : LocalDate.parse(value.trim());
    }

    protected LocalDateTime parseDateTime(String value) {
        return (value == null || value.trim().isEmpty()) ? null : LocalDateTime.parse(value.trim());
    }
}
