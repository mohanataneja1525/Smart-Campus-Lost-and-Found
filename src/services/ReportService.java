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
        List<String> safeCategories = categories != null ? categories : java.util.Collections.emptyList();
        List<LostItem> safeLost = lostItems != null ? lostItems : java.util.Collections.emptyList();
        List<FoundItem> safeFound = foundItems != null ? foundItems : java.util.Collections.emptyList();

        int[][] matrix = new int[safeCategories.size()][4];
        for (int row = 0; row < safeCategories.size(); row++) {
            String cat = safeCategories.get(row);
            if (cat == null) {
                continue;
            }
            for (LostItem lost : safeLost) {
                if (lost != null && cat.equalsIgnoreCase(lost.getCategory())) {
                    if (lost.getStatus() == ItemStatus.RETURNED) {
                        matrix[row][3]++;
                    } else if (lost.getStatus() == ItemStatus.CLAIMED) {
                        matrix[row][2]++;
                    } else {
                        matrix[row][0]++;
                    }
                }
            }
            for (FoundItem found : safeFound) {
                if (found != null && cat.equalsIgnoreCase(found.getCategory())) {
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
        List<LostItem> safeLost = lostItems != null ? lostItems : java.util.Collections.emptyList();
        List<FoundItem> safeFound = foundItems != null ? foundItems : java.util.Collections.emptyList();
        List<MatchResult> safeMatches = matches != null ? matches : java.util.Collections.emptyList();
        List<Claim> safeClaims = claims != null ? claims : java.util.Collections.emptyList();
        List<String> safeCategories = categories != null ? categories : java.util.Collections.emptyList();

        int[][] matrix = buildCategoryStatusMatrix(safeLost, safeFound, safeCategories);
        long highMatches = safeMatches.stream().filter(m -> m != null && m.getMatchLevel() == MatchLevel.HIGH).count();
        long approvedClaims = safeClaims.stream().filter(c -> c != null && c.getStatus() == ClaimStatus.APPROVED).count();
        long pendingClaims = safeClaims.stream().filter(c -> c != null && c.getStatus() == ClaimStatus.PENDING).count();

        StringBuilder sb = new StringBuilder();
        sb.append("====================================================================\n");
        sb.append("       SMART CAMPUS LOST & FOUND - RECOVERY & ANALYTICS REPORT      \n");
        sb.append("====================================================================\n");
        sb.append(String.format("Total Lost Reports   : %d%n", safeLost.size()));
        sb.append(String.format("Total Found Reports  : %d%n", safeFound.size()));
        sb.append(String.format("Match Candidates     : %d (High Confidence: %d)%n", safeMatches.size(), highMatches));
        sb.append(String.format("Ownership Claims     : %d (Approved: %d, Pending: %d)%n",
                safeClaims.size(), approvedClaims, pendingClaims));
        sb.append("--------------------------------------------------------------------\n");
        sb.append(String.format("%-16s | %-11s | %-12s | %-8s | %-8s%n",
                "Category", "Active Lost", "Active Found", "Claimed", "Returned"));
        sb.append("--------------------------------------------------------------------\n");

        for (int i = 0; i < safeCategories.size(); i++) {
            sb.append(String.format("%-16s | %-11d | %-12d | %-8d | %-8d%n",
                    safeCategories.get(i), matrix[i][0], matrix[i][1], matrix[i][2], matrix[i][3]));
        }
        sb.append("====================================================================\n");
        return sb.toString();
    }
}
