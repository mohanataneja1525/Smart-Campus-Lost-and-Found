package filehandling;

import exceptions.InvalidItemException;
import models.FoundItem;
import models.ItemStatus;
import models.LostItem;
import utilities.ValidationUtil;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Character-stream CSV import/export utility for LostItem and FoundItem collections
 * (Lectures 49-54: FileReader, FileWriter, BufferedReader, BufferedWriter, try-with-resources).
 */
public class CsvHandler {

    public static final String LOST_HEADER =
            "lost_id,user_id,item_name,category,description,location,lost_date,distinctive_marks,status";
    public static final String FOUND_HEADER =
            "found_id,user_id,item_name,category,description,location,found_date,storage_location,handed_to_security,status";

    /**
     * Holds successfully parsed items in an ArrayList plus any row-level validation errors.
     */
    public static class CsvImportResult<T> {
        private final ArrayList<T> items = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();

        public ArrayList<T> getItems() {
            return items;
        }

        public List<String> getErrors() {
            return errors;
        }

        public boolean hasErrors() {
            return !errors.isEmpty();
        }
    }

    public int exportLostItems(List<LostItem> items, String filePath) throws IOException {
        File target = prepareOutputFile(filePath);
        int count = 0;
        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(target, StandardCharsets.UTF_8))) {
            writer.write(LOST_HEADER);
            writer.newLine();
            if (items != null) {
                for (LostItem item : items) {
                    writer.write(formatLostRow(item));
                    writer.newLine();
                    count++;
                }
            }
        }
        return count;
    }

    public int exportFoundItems(List<FoundItem> items, String filePath) throws IOException {
        File target = prepareOutputFile(filePath);
        int count = 0;
        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(target, StandardCharsets.UTF_8))) {
            writer.write(FOUND_HEADER);
            writer.newLine();
            if (items != null) {
                for (FoundItem item : items) {
                    writer.write(formatFoundRow(item));
                    writer.newLine();
                    count++;
                }
            }
        }
        return count;
    }

    public CsvImportResult<LostItem> importLostItems(String filePath) throws IOException {
        File source = requireExistingFile(filePath);
        CsvImportResult<LostItem> result = new CsvImportResult<>();

        try (BufferedReader reader = new BufferedReader(
                new FileReader(source, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null || !header.trim().equalsIgnoreCase(LOST_HEADER)) {
                throw new IOException("Malformed Lost Items CSV header. Expected: " + LOST_HEADER);
            }
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    List<String> cols = parseCsvLine(line);
                    if (cols.size() != 9) {
                        throw new InvalidItemException("Expected 9 columns, found " + cols.size());
                    }
                    int lostId = parseIntSafe(cols.get(0), "lost_id", 0);
                    int userId = parseIntSafe(cols.get(1), "user_id", -1);
                    if (userId <= 0) {
                        throw new InvalidItemException("user_id must be a positive integer.");
                    }
                    String itemName = cols.get(2);
                    String category = cols.get(3);
                    String description = cols.get(4);
                    String location = cols.get(5);
                    LocalDate lostDate = ValidationUtil.parseDateStrict(cols.get(6));
                    String marks = cols.get(7);
                    ItemStatus status = parseLostStatus(cols.get(8));

                    LostItem item = new LostItem(lostId, userId, itemName, category, description,
                            location, lostDate, marks, status, null);
                    ValidationUtil.validateItem(item);
                    result.getItems().add(item);
                } catch (Exception e) {
                    result.getErrors().add("Line " + lineNo + ": " + e.getMessage());
                }
            }
        }
        return result;
    }

    public CsvImportResult<FoundItem> importFoundItems(String filePath) throws IOException {
        File source = requireExistingFile(filePath);
        CsvImportResult<FoundItem> result = new CsvImportResult<>();

        try (BufferedReader reader = new BufferedReader(
                new FileReader(source, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null || !header.trim().equalsIgnoreCase(FOUND_HEADER)) {
                throw new IOException("Malformed Found Items CSV header. Expected: " + FOUND_HEADER);
            }
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    List<String> cols = parseCsvLine(line);
                    if (cols.size() != 10) {
                        throw new InvalidItemException("Expected 10 columns, found " + cols.size());
                    }
                    int foundId = parseIntSafe(cols.get(0), "found_id", 0);
                    int userId = parseIntSafe(cols.get(1), "user_id", -1);
                    if (userId <= 0) {
                        throw new InvalidItemException("user_id must be a positive integer.");
                    }
                    String itemName = cols.get(2);
                    String category = cols.get(3);
                    String description = cols.get(4);
                    String location = cols.get(5);
                    LocalDate foundDate = ValidationUtil.parseDateStrict(cols.get(6));
                    String storageLocation = cols.get(7);
                    Boolean handedToSecurity = Boolean.valueOf(cols.get(8).trim());
                    ItemStatus status = parseFoundStatus(cols.get(9));

                    FoundItem item = new FoundItem(foundId, userId, itemName, category, description,
                            location, foundDate, storageLocation, handedToSecurity, status, null);
                    ValidationUtil.validateItem(item);
                    result.getItems().add(item);
                } catch (Exception e) {
                    result.getErrors().add("Line " + lineNo + ": " + e.getMessage());
                }
            }
        }
        return result;
    }

    private String formatLostRow(LostItem item) {
        return String.join(",",
                String.valueOf(item.getItemId()),
                String.valueOf(item.getUserId()),
                escapeCsv(item.getItemName()),
                escapeCsv(item.getCategory()),
                escapeCsv(item.getDescription()),
                escapeCsv(item.getLocation()),
                item.getEventDate() != null ? item.getEventDate().toString() : "",
                escapeCsv(item.getDistinctiveMarks()),
                item.getStatus() != null ? item.getStatus().name() : ItemStatus.OPEN.name()
        );
    }

    private String formatFoundRow(FoundItem item) {
        return String.join(",",
                String.valueOf(item.getItemId()),
                String.valueOf(item.getUserId()),
                escapeCsv(item.getItemName()),
                escapeCsv(item.getCategory()),
                escapeCsv(item.getDescription()),
                escapeCsv(item.getLocation()),
                item.getEventDate() != null ? item.getEventDate().toString() : "",
                escapeCsv(item.getStorageLocation()),
                String.valueOf(Boolean.TRUE.equals(item.getHandedToSecurity())),
                item.getStatus() != null ? item.getStatus().name() : ItemStatus.AVAILABLE.name()
        );
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String clean = value.replace("\r", " ").replace("\n", " ");
        if (clean.contains(",") || clean.contains("\"")) {
            return "\"" + clean.replace("\"", "\"\"") + "\"";
        }
        return clean;
    }

    /** Parses a single CSV line supporting double-quoted fields and escaped quotes (""). */
    public List<String> parseCsvLine(String line) throws IOException {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(ch);
                }
            }
        }
        if (inQuotes) {
            throw new IOException("Unclosed double quote in CSV row.");
        }
        fields.add(current.toString());
        return fields;
    }

    private int parseIntSafe(String text, String field, int defaultVal) throws InvalidItemException {
        if (text == null || text.trim().isEmpty()) {
            return defaultVal;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidItemException("Invalid integer for " + field + ": '" + text + "'", e);
        }
    }

    private ItemStatus parseLostStatus(String raw) throws InvalidItemException {
        if (raw == null || raw.trim().isEmpty()) {
            return ItemStatus.OPEN;
        }
        try {
            ItemStatus status = ItemStatus.valueOf(raw.trim().toUpperCase());
            if (status == ItemStatus.AVAILABLE) {
                throw new InvalidItemException("AVAILABLE is not a valid LostItem status.");
            }
            return status;
        } catch (IllegalArgumentException e) {
            throw new InvalidItemException("Invalid LostItem status: " + raw, e);
        }
    }

    private ItemStatus parseFoundStatus(String raw) throws InvalidItemException {
        if (raw == null || raw.trim().isEmpty()) {
            return ItemStatus.AVAILABLE;
        }
        try {
            ItemStatus status = ItemStatus.valueOf(raw.trim().toUpperCase());
            if (status == ItemStatus.OPEN) {
                throw new InvalidItemException("OPEN is not a valid FoundItem status.");
            }
            return status;
        } catch (IllegalArgumentException e) {
            throw new InvalidItemException("Invalid FoundItem status: " + raw, e);
        }
    }

    private File prepareOutputFile(String filePath) throws IOException {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IOException("Export file path cannot be empty.");
        }
        File file = new File(filePath.trim());
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Failed to create directory: " + parent.getPath());
        }
        return file;
    }

    private File requireExistingFile(String filePath) throws IOException {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IOException("Import file path cannot be empty.");
        }
        File file = new File(filePath.trim());
        if (!file.exists() || !file.isFile()) {
            throw new FileNotFoundException("CSV file not found: " + file.getPath());
        }
        return file;
    }
}
