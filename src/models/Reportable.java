package models;

/**
 * Interface for entities that can produce formatted text summaries for reports and UI.
 */
public interface Reportable {
    String getReportType();
    String generateSummary();
}
