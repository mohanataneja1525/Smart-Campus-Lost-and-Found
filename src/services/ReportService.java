package services;

import models.Claim;
import models.ClaimStatus;
import models.FoundItem;
import models.ItemStatus;
import models.LostItem;
import models.MatchLevel;
import models.MatchResult;

import java.util.List;

/**
 * Generates analytics matrices (2D arrays) and formatted recovery reports
 * using StringBuilder, StringBuffer, and String.format (Lectures 6-9).
 */
public class ReportService {

    private final StringBuffer sessionAuditBuffer = new StringBuffer();

    public void appendAuditLine(String entry) {
        if (entry != null && !entry.trim().isEmpty()) {
            sessionAuditBuffer.append(entry.trim()).append(System.lineSeparator());
        }
    }

    public String getSessionAuditLog() {
        return sessionAuditBuffer.toString();
    }

    /**
     * Builds a 2D int[categories.size()][4] statistics matrix:
     * Col 0 = Active Lost, Col 1 = Active Found, Col 2 = Claimed, Col 3 = Returned.
     */
    public int[][] buildCategoryStatusMatrix(List<LostItem> lostItems,
                                             List<FoundItem> foundItems,
                                             List<String> categories) {
        int[][] matrix = new int[categories.size()][4];
        for (int row = 0; row < categories.size(); row++) {
            String cat = categories.get(row);
            for (LostItem lost : lostItems) {
                if (cat.equalsIgnoreCase(lost.getCategory())) {
                    if (lost.getStatus() == ItemStatus.RETURNED) {
                        matrix[row][3]++;
                    } else if (lost.getStatus() == ItemStatus.CLAIMED) {
                        matrix[row][2]++;
                    } else {
                        matrix[row][0]++;
                    }
                }
            }
            for (FoundItem found : foundItems) {
                if (cat.equalsIgnoreCase(found.getCategory())) {
                    if (found.getStatus() == ItemStatus.RETURNED) {
                        matrix[row][3]++;
                    } else if (found.getStatus() == ItemStatus.CLAIMED) {
                        matrix[row][2]++;
                    } else {
                        matrix[row][1]++;
                    }
                }
            }
        }
        return matrix;
    }

    /**
     * Generates a formatted campus Lost & Found recovery report using StringBuilder.
     */
    public String generateFormattedRecoveryReport(List<LostItem> lostItems,
                                                  List<FoundItem> foundItems,
                                                  List<MatchResult> matches,
                                                  List<Claim> claims,
                                                  List<String> categories) {
        int[][] matrix = buildCategoryStatusMatrix(lostItems, foundItems, categories);
        long highMatches = matches.stream().filter(m -> m.getMatchLevel() == MatchLevel.HIGH).count();
        long approvedClaims = claims.stream().filter(c -> c.getStatus() == ClaimStatus.APPROVED).count();
        long pendingClaims = claims.stream().filter(c -> c.getStatus() == ClaimStatus.PENDING).count();

        StringBuilder sb = new StringBuilder();
        sb.append("====================================================================\n");
        sb.append("       SMART CAMPUS LOST & FOUND - RECOVERY & ANALYTICS REPORT      \n");
        sb.append("====================================================================\n");
        sb.append(String.format("Total Lost Reports   : %d%n", lostItems.size()));
        sb.append(String.format("Total Found Reports  : %d%n", foundItems.size()));
        sb.append(String.format("Match Candidates     : %d (High Confidence: %d)%n", matches.size(), highMatches));
        sb.append(String.format("Ownership Claims     : %d (Approved: %d, Pending: %d)%n",
                claims.size(), approvedClaims, pendingClaims));
        sb.append("--------------------------------------------------------------------\n");
        sb.append(String.format("%-16s | %-11s | %-12s | %-8s | %-8s%n",
                "Category", "Active Lost", "Active Found", "Claimed", "Returned"));
        sb.append("--------------------------------------------------------------------\n");

        for (int i = 0; i < categories.size(); i++) {
            sb.append(String.format("%-16s | %-11d | %-12d | %-8d | %-8d%n",
                    categories.get(i), matrix[i][0], matrix[i][1], matrix[i][2], matrix[i][3]));
        }
        sb.append("====================================================================\n");
        return sb.toString();
    }
}
