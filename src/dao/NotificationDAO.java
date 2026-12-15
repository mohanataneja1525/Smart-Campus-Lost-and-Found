package dao;

import exceptions.StorageException;
import models.Notification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * File-backed Data Access Object for notifications (data/store/notifications.dat).
 */
public class NotificationDAO extends BaseDAO {

    private final List<Notification> notifications = new ArrayList<>();
    private int nextId = 1;

    public NotificationDAO() {
        this(DEFAULT_STORE_DIR);
    }

    public NotificationDAO(String storageDir) {
        super(storageDir, "notifications.dat");
        load();
    }

    private synchronized void load() {
        notifications.clear();
        nextId = 1;
        try {
            for (String line : readAllLines()) {
                try {
                    List<String> c = splitCells(line);
                    if (c.size() < 5) {
                        System.err.println("[NotificationDAO] Skipping malformed record: " + line);
                        continue;
                    }
                    int id = Integer.parseInt(c.get(0));
                    int userId = Integer.parseInt(c.get(1));
                    String message = c.get(2);
                    Boolean isRead = Boolean.valueOf(c.get(3));
                    LocalDateTime createdAt = parseDateTime(c.get(4));

                    notifications.add(new Notification(id, userId, message, isRead, createdAt));
                    if (id >= nextId) {
                        nextId = id + 1;
                    }
                } catch (Exception lineEx) {
                    System.err.println("[NotificationDAO] Skipping corrupted line: " + lineEx.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("[NotificationDAO] Failed loading notifications.dat: " + e.getMessage());
        }
    }

    private void saveToFile() throws StorageException {
        List<String> lines = new ArrayList<>();
        for (Notification n : notifications) {
            lines.add(joinCells(
                    String.valueOf(n.getNotificationId()),
                    String.valueOf(n.getUserId()),
                    n.getMessage(),
                    String.valueOf(Boolean.TRUE.equals(n.getRead())),
                    n.getCreatedAt() != null ? n.getCreatedAt().toString() : ""
            ));
        }
        writeAllLines(lines);
    }

    public synchronized int insert(Notification notification) throws StorageException {
        if (notification == null || notification.getUserId() <= 0
                || notification.getMessage() == null || notification.getMessage().trim().isEmpty()) {
            throw new IllegalArgumentException("Notification requires a valid userId and non-empty message.");
        }
        String cleanMessage = notification.getMessage().trim();
        if (cleanMessage.length() > 500) {
            cleanMessage = cleanMessage.substring(0, 497) + "...";
        }
        notification.setMessage(cleanMessage);
        if (notification.getRead() == null) {
            notification.setRead(Boolean.FALSE);
        }

        int id = nextId++;
        notification.setNotificationId(id);
        if (notification.getCreatedAt() == null) {
            notification.setCreatedAt(LocalDateTime.now());
        }
        notifications.add(notification);
        saveToFile();
        return id;
    }

    public synchronized Notification findById(int notificationId) {
        for (Notification n : notifications) {
            if (n.getNotificationId() == notificationId) {
                return n;
            }
        }
        return null;
    }

    public synchronized List<Notification> findByUserId(int userId) {
        List<Notification> res = new ArrayList<>();
        for (Notification n : notifications) {
            if (n.getUserId() == userId) {
                res.add(n);
            }
        }
        res.sort((a, b) -> Integer.compare(b.getNotificationId(), a.getNotificationId()));
        return res;
    }

    public synchronized List<Notification> findUnreadByUserId(int userId) {
        List<Notification> res = new ArrayList<>();
        for (Notification n : findByUserId(userId)) {
            if (!Boolean.TRUE.equals(n.getRead())) {
                res.add(n);
            }
        }
        return res;
    }

    public synchronized boolean markAsRead(int notificationId) throws StorageException {
        Notification n = findById(notificationId);
        if (n == null) {
            return false;
        }
        n.setRead(Boolean.TRUE);
        saveToFile();
        return true;
    }

    public synchronized int markAllAsRead(int userId) throws StorageException {
        int updated = 0;
        for (Notification n : notifications) {
            if (n.getUserId() == userId && !Boolean.TRUE.equals(n.getRead())) {
                n.setRead(Boolean.TRUE);
                updated++;
            }
        }
        if (updated > 0) {
            saveToFile();
        }
        return updated;
    }

    public synchronized boolean deleteById(int notificationId) throws StorageException {
        for (int i = 0; i < notifications.size(); i++) {
            if (notifications.get(i).getNotificationId() == notificationId) {
                notifications.remove(i);
                saveToFile();
                return true;
            }
        }
        return false;
    }
}
