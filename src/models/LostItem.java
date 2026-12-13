package models;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents an item reported as lost by a student.
 */
public class LostItem extends CampusItem {

    private String distinctiveMarks;

    public LostItem() {
        super();
        setStatus(ItemStatus.OPEN);
    }

    public LostItem(int userId, String itemName, String category, String description,
                    String location, LocalDate lostDate, String distinctiveMarks) {
        super(userId, itemName, category, description, location, lostDate, ItemStatus.OPEN);
        this.distinctiveMarks = distinctiveMarks;
    }

    public LostItem(int lostId, int userId, String itemName, String category, String description,
                    String location, LocalDate lostDate, String distinctiveMarks,
                    ItemStatus status, LocalDateTime createdAt) {
        super(lostId, userId, itemName, category, description, location, lostDate, status, createdAt);
        this.distinctiveMarks = distinctiveMarks;
    }

    @Override
    public String getReportType() {
        return "LOST";
    }

    @Override
    public String generateSummary() {
        String marks = (distinctiveMarks != null && !distinctiveMarks.trim().isEmpty())
                ? " | Marks: " + distinctiveMarks
                : "";
        return super.generateSummary() + marks;
    }

    public String getDistinctiveMarks() {
        return distinctiveMarks;
    }

    public void setDistinctiveMarks(String distinctiveMarks) {
        this.distinctiveMarks = distinctiveMarks;
    }
}
