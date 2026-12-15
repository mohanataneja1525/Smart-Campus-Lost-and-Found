package dao;

import exceptions.DuplicateReportException;
import exceptions.InvalidItemException;
import exceptions.StorageException;
import models.FoundItem;
import models.ItemStatus;
import utilities.ValidationUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * File-backed Data Access Object for FoundItem CRUD operations using ArrayList and local file storage.
 */
public class FoundItemDAO extends BaseDAO {

    private static final String DEFAULT_STORAGE_LOCATION = "Campus Security Desk";

    private final List<FoundItem> items = new ArrayList<>();
    private int nextId = 1;

    public FoundItemDAO() {
        this(DEFAULT_STORE_DIR);
    }

    public FoundItemDAO(String storageDir) {
        super(storageDir, "found_items.dat");
        loadOrSeed();
    }

    private synchronized void loadOrSeed() {
        items.clear();
        nextId = 1;
        try {
            if (!storageFile.exists()) {
                seedDefaultFoundItems();
                saveToFile();
                return;
            }
            for (String line : readAllLines()) {
                try {
                    List<String> c = splitCells(line);
                    if (c.size() < 11) {
                        System.err.println("[FoundItemDAO] Skipping malformed record: " + line);
                        continue;
                    }
                    int id = Integer.parseInt(c.get(0));
                    int userId = Integer.parseInt(c.get(1));
                    String name = c.get(2);
                    String cat = c.get(3);
                    String desc = c.get(4);
                    String loc = c.get(5);
                    LocalDate date = parseDate(c.get(6));
                    String storageLoc = c.get(7);
                    Boolean handed = Boolean.valueOf(c.get(8));
                    ItemStatus status = ItemStatus.valueOf(c.get(9));
                    LocalDateTime createdAt = parseDateTime(c.get(10));

                    items.add(new FoundItem(id, userId, name, cat, desc, loc, date,
                            storageLoc, handed, status, createdAt));
                    if (id >= nextId) {
                        nextId = id + 1;
                    }
                } catch (Exception lineEx) {
                    System.err.println("[FoundItemDAO] Skipping corrupted line: " + lineEx.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("[FoundItemDAO] Failed loading found_items.dat: " + e.getMessage());
        }
    }

    private void seedDefaultFoundItems() {
        items.add(new FoundItem(1, 3, "Black Wallet", "Wallet",
                "Black leather bi-fold wallet containing student ID 25CSE001 and metro pass",
                "Central Library - 2nd Floor Reading Table", LocalDate.now().minusDays(1),
                "Main Gate Security Desk", Boolean.TRUE, ItemStatus.AVAILABLE, LocalDateTime.now()));
        items.add(new FoundItem(2, 3, "Silver Metal Keys", "Keys",
                "Bunch of 3 hostel keys with red circular keychain",
                "Cafeteria - Counter 2", LocalDate.now().minusDays(1),
                "Main Gate Security Desk", Boolean.TRUE, ItemStatus.AVAILABLE, LocalDateTime.now()));
        nextId = 3;
    }

    private void saveToFile() throws StorageException {
        List<String> lines = new ArrayList<>();
        for (FoundItem item : items) {
            lines.add(joinCells(
                    String.valueOf(item.getItemId()),
                    String.valueOf(item.getUserId()),
                    item.getItemName(),
                    item.getCategory(),
                    item.getDescription(),
                    item.getLocation(),
                    item.getEventDate() != null ? item.getEventDate().toString() : "",
                    nullableString(item.getStorageLocation()),
                    String.valueOf(Boolean.TRUE.equals(item.getHandedToSecurity())),
                    item.getStatus().name(),
                    item.getCreatedAt() != null ? item.getCreatedAt().toString() : ""
            ));
        }
        writeAllLines(lines);
    }

    public synchronized int insert(FoundItem item)
            throws InvalidItemException, DuplicateReportException, StorageException {
        ValidationUtil.validateItem(item);
        if (item.getUserId() <= 0) {
            throw new InvalidItemException("Valid reporter userId is required.");
        }
        ItemStatus status = item.getStatus() != null ? item.getStatus() : ItemStatus.AVAILABLE;
        validateFoundStatus(status);
        item.setStatus(status);

        String storageLoc = (item.getStorageLocation() == null || item.getStorageLocation().trim().isEmpty())
                ? DEFAULT_STORAGE_LOCATION
                : item.getStorageLocation().trim();
        item.setStorageLocation(storageLoc);
        item.setHandedToSecurity(Boolean.TRUE.equals(item.getHandedToSecurity()));

        if (isDuplicateActiveReport(item)) {
            throw new DuplicateReportException(
                    "An active found report already exists for '" + item.getItemName()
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

    public synchronized FoundItem findById(int foundId) {
        for (FoundItem item : items) {
            if (item.getItemId() == foundId) {
                return item;
            }
        }
        return null;
    }

    public synchronized List<FoundItem> findAll() {
        List<FoundItem> copy = new ArrayList<>(items);
        Collections.sort(copy);
        return copy;
    }

    public synchronized List<FoundItem> findByUserId(int userId) {
        List<FoundItem> res = new ArrayList<>();
        for (FoundItem item : items) {
            if (item.getUserId() == userId) {
                res.add(item);
            }
        }
        Collections.sort(res);
        return res;
    }

    public synchronized List<FoundItem> findByStatus(ItemStatus status) throws InvalidItemException {
        validateFoundStatus(status);
        List<FoundItem> res = new ArrayList<>();
        for (FoundItem item : items) {
            if (item.getStatus() == status) {
                res.add(item);
            }
        }
        Collections.sort(res);
        return res;
    }

    public synchronized List<FoundItem> findByCategory(String category) throws InvalidItemException {
        String clean = ValidationUtil.requireNonBlank(category, "Category");
        List<FoundItem> res = new ArrayList<>();
        for (FoundItem item : items) {
            if (clean.equalsIgnoreCase(item.getCategory())) {
                res.add(item);
            }
        }
        Collections.sort(res);
        return res;
    }

    public synchronized boolean update(FoundItem updated) throws InvalidItemException, StorageException {
        ValidationUtil.validateItem(updated);
        if (updated.getItemId() <= 0) {
            throw new InvalidItemException("Valid found_id is required to update a found item.");
        }
        validateFoundStatus(updated.getStatus());

        String storageLoc = (updated.getStorageLocation() == null || updated.getStorageLocation().trim().isEmpty())
                ? DEFAULT_STORAGE_LOCATION
                : updated.getStorageLocation().trim();
        updated.setStorageLocation(storageLoc);
        updated.setHandedToSecurity(Boolean.TRUE.equals(updated.getHandedToSecurity()));

        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getItemId() == updated.getItemId()) {
                items.set(i, updated);
                saveToFile();
                return true;
            }
        }
        return false;
    }

    public synchronized boolean updateStatus(int foundId, ItemStatus newStatus)
            throws InvalidItemException, StorageException {
        if (foundId <= 0) {
            throw new InvalidItemException("Valid found_id is required.");
        }
        validateFoundStatus(newStatus);
        FoundItem existing = findById(foundId);
        if (existing == null) {
            return false;
        }
        existing.setStatus(newStatus);
        saveToFile();
        return true;
    }

    public synchronized boolean deleteById(int foundId) throws StorageException {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getItemId() == foundId) {
                items.remove(i);
                saveToFile();
                return true;
            }
        }
        return false;
    }

    private boolean isDuplicateActiveReport(FoundItem candidate) {
        for (FoundItem existing : items) {
            if (existing.getUserId() == candidate.getUserId()
                    && existing.getItemName() != null
                    && existing.getItemName().equalsIgnoreCase(candidate.getItemName())
                    && existing.getLocation() != null
                    && existing.getLocation().equalsIgnoreCase(candidate.getLocation())
                    && java.util.Objects.equals(existing.getEventDate(), candidate.getEventDate())
                    && (existing.getStatus() == ItemStatus.AVAILABLE || existing.getStatus() == ItemStatus.MATCHED)) {
                return true;
            }
        }
        return false;
    }

    private void validateFoundStatus(ItemStatus status) throws InvalidItemException {
        if (status == null || status == ItemStatus.OPEN) {
            throw new InvalidItemException(
                    "Invalid status for FoundItem. Allowed: AVAILABLE, MATCHED, CLAIMED, RETURNED.");
        }
    }
}
