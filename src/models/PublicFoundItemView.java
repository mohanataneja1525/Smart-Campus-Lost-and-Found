package models;

import java.time.LocalDate;

/**
 * Restricted public projection of a FoundItem for student-facing listings.
 * Excludes confidential description, storage location, security handover status,
 * exact sub-location clues, and finder identity/contact details.
 */
public class PublicFoundItemView implements Searchable {

    private final int foundId;
    private final String itemName;
    private final String category;
    private final String approximateLocation;
    private final LocalDate foundDate;
    private final ItemStatus status;

    public PublicFoundItemView(int foundId, String itemName, String category,
                               String approximateLocation, LocalDate foundDate, ItemStatus status) {
        this.foundId = foundId;
        this.itemName = itemName;
        this.category = category;
        this.approximateLocation = approximateLocation;
        this.foundDate = foundDate;
        this.status = status;
    }

    public static PublicFoundItemView fromFoundItem(FoundItem item) {
        if (item == null) {
            return null;
        }
        return new PublicFoundItemView(
                item.getItemId(),
                item.getItemName(),
                item.getCategory(),
                toApproximateLocation(item.getLocation()),
                item.getEventDate(),
                item.getStatus()
        );
    }

    public static String toApproximateLocation(String fullLocation) {
        if (fullLocation == null || fullLocation.trim().isEmpty()) {
            return "Campus Area";
        }
        String trimmed = fullLocation.trim();
        int dashIdx = trimmed.indexOf(" - ");
        if (dashIdx > 0) {
            return trimmed.substring(0, dashIdx).trim() + " (Area)";
        }
        int commaIdx = trimmed.indexOf(',');
        if (commaIdx > 0) {
            return trimmed.substring(0, commaIdx).trim() + " (Area)";
        }
        return trimmed;
    }

    @Override
    public boolean matchesKeyword(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return true;
        }
        String needle = keyword.trim().toLowerCase();
        return containsIgnoreCase(itemName, needle)
                || containsIgnoreCase(category, needle)
                || containsIgnoreCase(approximateLocation, needle);
    }

    private boolean containsIgnoreCase(String value, String lowerNeedle) {
        return value != null && value.toLowerCase().contains(lowerNeedle);
    }

    public int getFoundId() {
        return foundId;
    }

    public String getItemName() {
        return itemName;
    }

    public String getCategory() {
        return category;
    }

    public String getApproximateLocation() {
        return approximateLocation;
    }

    public LocalDate getFoundDate() {
        return foundDate;
    }

    public ItemStatus getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return String.format("[FOUND #%d] %s (%s) @ %s on %s [%s]",
                foundId, itemName, category, approximateLocation, foundDate, status);
    }
}
