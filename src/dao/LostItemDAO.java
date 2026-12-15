package dao;

import exceptions.DuplicateReportException;
import exceptions.InvalidItemException;
import exceptions.StorageException;
import models.ItemStatus;
import models.LostItem;
import utilities.ValidationUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * File-backed Data Access Object for LostItem CRUD operations using ArrayList and local file storage.
 */
public class LostItemDAO extends BaseDAO {

    private final List<LostItem> items = new ArrayList<>();
    private int nextId = 1;

    public LostItemDAO() {
        this(DEFAULT_STORE_DIR);
    }

    public LostItemDAO(String storageDir) {
        super(storageDir, "lost_items.dat");
        loadOrSeed();
    }

    private synchronized void loadOrSeed() {
        items.clear();
        nextId = 1;
        try {
            if (!storageFile.exists()) {
                seedDefaultLostItems();
                saveToFile();
                return;
            }
            for (String line : readAllLines()) {
                try {
                    List<String> c = splitCells(line);
                    if (c.size() < 10) {
                        System.err.println("[LostItemDAO] Skipping malformed record: " + line);
                        continue;
                    }
                    int id = Integer.parseInt(c.get(0));
                    int userId = Integer.parseInt(c.get(1));
                    String name = c.get(2);
                    String cat = c.get(3);
                    String desc = c.get(4);
                    String loc = c.get(5);
                    LocalDate date = parseDate(c.get(6));
                    String marks = emptyToNull(c.get(7));
                    ItemStatus status = ItemStatus.valueOf(c.get(8));
                    LocalDateTime createdAt = parseDateTime(c.get(9));

                    items.add(new LostItem(id, userId, name, cat, desc, loc, date, marks, status, createdAt));
                    if (id >= nextId) {
                        nextId = id + 1;
                    }
                } catch (Exception lineEx) {
                    System.err.println("[LostItemDAO] Skipping corrupted line: " + lineEx.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("[LostItemDAO] Failed loading lost_items.dat: " + e.getMessage());
        }
    }

    private void seedDefaultLostItems() {
        items.add(new LostItem(1, 2, "Black Leather Wallet", "Wallet",
                "Black bi-fold wallet containing student ID and metro card",
                "Central Library", LocalDate.now().minusDays(2), "Blue keychain loop",
                ItemStatus.OPEN, LocalDateTime.now()));
        items.add(new LostItem(2, 2, "HP USB-C Laptop Charger", "Electronics",
                "65W black HP laptop charger with white cable tie",
                "Academic Block B", LocalDate.now().minusDays(1), "Small white sticker on adapter",
                ItemStatus.OPEN, LocalDateTime.now()));
        nextId = 3;
    }

    private void saveToFile() throws StorageException {
        List<String> lines = new ArrayList<>();
        for (LostItem item : items) {
            lines.add(joinCells(
                    String.valueOf(item.getItemId()),
                    String.valueOf(item.getUserId()),
                    item.getItemName(),
                    item.getCategory(),
                    item.getDescription(),
                    item.getLocation(),
                    item.getEventDate() != null ? item.getEventDate().toString() : "",
                    nullableString(item.getDistinctiveMarks()),
                    item.getStatus().name(),
                    item.getCreatedAt() != null ? item.getCreatedAt().toString() : ""
            ));
        }
        writeAllLines(lines);
    }

    public synchronized int insert(LostItem item)
            throws InvalidItemException, DuplicateReportException, StorageException {
        ValidationUtil.validateItem(item);
        if (item.getUserId() <= 0) {
            throw new InvalidItemException("Valid reporter userId is required.");
        }
        ItemStatus status = item.getStatus() != null ? item.getStatus() : ItemStatus.OPEN;
        validateLostStatus(status);
        item.setStatus(status);

        if (isDuplicateActiveReport(item)) {
            throw new DuplicateReportException(
                    "An active lost report already exists for '" + item.getItemName()
                            + "' at '" + item.getLocation() + "' on " + item.getEventDate() + ".");
        }

        int id = nextId++;
        item.setItemId(id);
        if (item.getCreatedAt() == null) {
            item.setCreatedAt(LocalDateTime.now());
        }
        items.add(item);
        saveToFile();
        return id;
    }

    public synchronized LostItem findById(int lostId) {
        for (LostItem item : items) {
            if (item.getItemId() == lostId) {
                return item;
            }
        }
        return null;
    }

    public synchronized List<LostItem> findAll() {
        List<LostItem> copy = new ArrayList<>(items);
        Collections.sort(copy);
        return copy;
    }

    public synchronized List<LostItem> findByUserId(int userId) {
        List<LostItem> res = new ArrayList<>();
        for (LostItem item : items) {
            if (item.getUserId() == userId) {
                res.add(item);
            }
        }
        Collections.sort(res);
        return res;
    }

    public synchronized List<LostItem> findByStatus(ItemStatus status) throws InvalidItemException {
        validateLostStatus(status);
        List<LostItem> res = new ArrayList<>();
        for (LostItem item : items) {
            if (item.getStatus() == status) {
                res.add(item);
            }
        }
        Collections.sort(res);
        return res;
    }

    public synchronized List<LostItem> findByCategory(String category) throws InvalidItemException {
        String clean = ValidationUtil.requireNonBlank(category, "Category");
        List<LostItem> res = new ArrayList<>();
        for (LostItem item : items) {
            if (clean.equalsIgnoreCase(item.getCategory())) {
                res.add(item);
            }
        }
        Collections.sort(res);
        return res;
    }

    public synchronized boolean update(LostItem updated) throws InvalidItemException, StorageException {
        ValidationUtil.validateItem(updated);
        if (updated.getItemId() <= 0) {
            throw new InvalidItemException("Valid lost_id is required to update a lost item.");
        }
        validateLostStatus(updated.getStatus());

        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getItemId() == updated.getItemId()) {
                items.set(i, updated);
                saveToFile();
                return true;
            }
        }
        return false;
    }

    public synchronized boolean updateStatus(int lostId, ItemStatus newStatus)
            throws InvalidItemException, StorageException {
        if (lostId <= 0) {
            throw new InvalidItemException("Valid lost_id is required.");
        }
        validateLostStatus(newStatus);
        LostItem existing = findById(lostId);
        if (existing == null) {
            return false;
        }
        existing.setStatus(newStatus);
        saveToFile();
        return true;
    }

    public synchronized boolean deleteById(int lostId) throws StorageException {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getItemId() == lostId) {
                items.remove(i);
                saveToFile();
                return true;
            }
        }
        return false;
    }

    private boolean isDuplicateActiveReport(LostItem candidate) {
        for (LostItem existing : items) {
            if (existing.getUserId() == candidate.getUserId()
                    && existing.getItemName() != null
                    && existing.getItemName().equalsIgnoreCase(candidate.getItemName())
                    && existing.getLocation() != null
                    && existing.getLocation().equalsIgnoreCase(candidate.getLocation())
                    && java.util.Objects.equals(existing.getEventDate(), candidate.getEventDate())
                    && (existing.getStatus() == ItemStatus.OPEN || existing.getStatus() == ItemStatus.MATCHED)) {
                return true;
            }
        }
        return false;
    }

    private void validateLostStatus(ItemStatus status) throws InvalidItemException {
        if (status == null || status == ItemStatus.AVAILABLE) {
            throw new InvalidItemException(
                    "Invalid status for LostItem. Allowed: OPEN, MATCHED, CLAIMED, RETURNED.");
        }
    }
}
