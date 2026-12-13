package models;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Abstract base class for lost and found campus belongings.
 * Demonstrates inheritance, abstraction, interfaces (Searchable, Reportable, Comparable),
 * method overloading, static counters, and encapsulation.
 */
public abstract class CampusItem implements Searchable, Reportable, Comparable<CampusItem> {

    private static int totalCreatedInstances = 0;

    private int itemId;
    private int userId;
    private String itemName;
    private String category;
    private String description;
    private String location;
    private LocalDate eventDate;
    private ItemStatus status;
    private LocalDateTime createdAt;

    public CampusItem() {
        totalCreatedInstances++;
        this.createdAt = LocalDateTime.now();
    }

    public CampusItem(int userId, String itemName, String category,
                      String description, String location, LocalDate eventDate, ItemStatus status) {
        this();
        this.userId = userId;
        this.itemName = itemName;
        this.category = category;
        this.description = description;
        this.location = location;
        this.eventDate = eventDate;
        this.status = status;
    }

    public CampusItem(int itemId, int userId, String itemName, String category,
                      String description, String location, LocalDate eventDate,
                      ItemStatus status, LocalDateTime createdAt) {
        this(userId, itemName, category, description, location, eventDate, status);
        this.itemId = itemId;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static int getTotalCreatedInstances() {
        return totalCreatedInstances;
    }

    @Override
    public boolean matchesKeyword(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return true;
        }
        String needle = keyword.trim().toLowerCase();
        return containsIgnoreCase(itemName, needle)
                || containsIgnoreCase(category, needle)
                || containsIgnoreCase(description, needle)
                || containsIgnoreCase(location, needle);
    }

    /** Overloaded helper supporting field-restricted search. */
    public boolean matchesKeyword(String keyword, boolean searchDescription) {
        if (!searchDescription) {
            if (keyword == null || keyword.trim().isEmpty()) {
                return true;
            }
            String needle = keyword.trim().toLowerCase();
            return containsIgnoreCase(itemName, needle) || containsIgnoreCase(category, needle);
        }
        return matchesKeyword(keyword);
    }

    private boolean containsIgnoreCase(String value, String lowerNeedle) {
        return value != null && value.toLowerCase().contains(lowerNeedle);
    }

    @Override
    public String generateSummary() {
        return String.format("[%s #%d] %s (%s) @ %s on %s [%s]",
                getReportType(), itemId, itemName, category, location, eventDate, status);
    }

    /** Natural ordering: newest eventDate first, then itemName alphabetically. */
    @Override
    public int compareTo(CampusItem other) {
        if (other == null) {
            return -1;
        }
        if (this.eventDate != null && other.eventDate != null) {
            int dateCmp = other.eventDate.compareTo(this.eventDate);
            if (dateCmp != 0) {
                return dateCmp;
            }
        }
        String thisName = this.itemName != null ? this.itemName : "";
        String otherName = other.itemName != null ? other.itemName : "";
        return thisName.compareToIgnoreCase(otherName);
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDate eventDate) {
        this.eventDate = eventDate;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public void setStatus(ItemStatus status) {
        this.status = status;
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
