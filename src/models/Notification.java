package models;

import java.time.LocalDateTime;

/**
 * Represents an in-app notification delivered to a student or admin.
 */
public class Notification implements Reportable {

    private int notificationId;
    private int userId;
    private String message;
    private Boolean read;
    private LocalDateTime createdAt;

    public Notification() {
        this.read = Boolean.FALSE;
        this.createdAt = LocalDateTime.now();
    }

    public Notification(int userId, String message) {
        this();
        this.userId = userId;
        this.message = message;
    }

    public Notification(int notificationId, int userId, String message,
                        Boolean read, LocalDateTime createdAt) {
        this.notificationId = notificationId;
        this.userId = userId;
        this.message = message;
        this.read = read != null ? read : Boolean.FALSE;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    @Override
    public String getReportType() {
        return "NOTIFICATION";
    }

    @Override
    public String generateSummary() {
        String state = Boolean.TRUE.equals(read) ? "READ" : "UNREAD";
        return String.format("[%s] User#%d: %s", state, userId, message);
    }

    public int getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(int notificationId) {
        this.notificationId = notificationId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Boolean getRead() {
        return read;
    }

    public void setRead(Boolean read) {
        this.read = read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return generateSummary();
    }
}
