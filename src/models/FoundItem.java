package models;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents an item reported as found on campus.
 */
public class FoundItem extends CampusItem {

    private String storageLocation;
    private Boolean handedToSecurity;

    public FoundItem() {
        super();
        setStatus(ItemStatus.AVAILABLE);
        this.handedToSecurity = Boolean.FALSE;
    }

    public FoundItem(int userId, String itemName, String category, String description,
                     String location, LocalDate foundDate, String storageLocation, Boolean handedToSecurity) {
        super(userId, itemName, category, description, location, foundDate, ItemStatus.AVAILABLE);
        this.storageLocation = storageLocation;
        this.handedToSecurity = handedToSecurity != null ? handedToSecurity : Boolean.FALSE;
    }

    public FoundItem(int foundId, int userId, String itemName, String category, String description,
                     String location, LocalDate foundDate, String storageLocation, Boolean handedToSecurity,
                     ItemStatus status, LocalDateTime createdAt) {
        super(foundId, userId, itemName, category, description, location, foundDate, status, createdAt);
        this.storageLocation = storageLocation;
        this.handedToSecurity = handedToSecurity != null ? handedToSecurity : Boolean.FALSE;
    }

    @Override
    public String getReportType() {
        return "FOUND";
    }

    @Override
    public String generateSummary() {
        String storedAt = (storageLocation != null && !storageLocation.trim().isEmpty())
                ? storageLocation
                : "Finder";
        return super.generateSummary() + " | Stored: " + storedAt;
    }

    public String getStorageLocation() {
        return storageLocation;
    }

    public void setStorageLocation(String storageLocation) {
        this.storageLocation = storageLocation;
    }

    public Boolean getHandedToSecurity() {
        return handedToSecurity;
    }

    public void setHandedToSecurity(Boolean handedToSecurity) {
        this.handedToSecurity = handedToSecurity;
    }
}
