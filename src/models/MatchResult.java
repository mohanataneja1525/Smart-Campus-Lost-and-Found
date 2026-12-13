package models;

import java.time.LocalDateTime;

/**
 * Represents a Smart Matching candidate pairing a LostItem and a FoundItem.
 * Demonstrates Wrapper Classes (Integer, Double, Boolean) and Comparable.
 */
public class MatchResult implements Comparable<MatchResult>, Reportable {

    private Integer matchId;
    private Integer lostId;
    private Integer foundId;
    private Double matchScore;
    private MatchLevel matchLevel;
    private Boolean adminReviewed;
    private LocalDateTime matchedAt;

    public MatchResult() {
        this.adminReviewed = Boolean.FALSE;
        this.matchedAt = LocalDateTime.now();
    }

    public MatchResult(Integer lostId, Integer foundId, Double matchScore) {
        this();
        this.lostId = lostId;
        this.foundId = foundId;
        this.matchScore = matchScore;
        this.matchLevel = MatchLevel.fromScore(matchScore != null ? matchScore : 0.0);
    }

    public MatchResult(Integer matchId, Integer lostId, Integer foundId, Double matchScore,
                       MatchLevel matchLevel, Boolean adminReviewed, LocalDateTime matchedAt) {
        this.matchId = matchId;
        this.lostId = lostId;
        this.foundId = foundId;
        this.matchScore = matchScore;
        this.matchLevel = matchLevel;
        this.adminReviewed = adminReviewed != null ? adminReviewed : Boolean.FALSE;
        this.matchedAt = matchedAt != null ? matchedAt : LocalDateTime.now();
    }

    @Override
    public int compareTo(MatchResult other) {
        if (other == null) {
            return -1;
        }
        double thisVal = this.matchScore != null ? this.matchScore : 0.0;
        double otherVal = other.matchScore != null ? other.matchScore : 0.0;
        return Double.compare(otherVal, thisVal);
    }

    @Override
    public String getReportType() {
        return "MATCH";
    }

    @Override
    public String generateSummary() {
        return String.format("Match #%s: Lost#%d <-> Found#%d | Score: %.1f%% (%s)",
                matchId != null ? matchId : "NEW", lostId, foundId, matchScore, matchLevel);
    }

    public Integer getMatchId() {
        return matchId;
    }

    public void setMatchId(Integer matchId) {
        this.matchId = matchId;
    }

    public Integer getLostId() {
        return lostId;
    }

    public void setLostId(Integer lostId) {
        this.lostId = lostId;
    }

    public Integer getFoundId() {
        return foundId;
    }

    public void setFoundId(Integer foundId) {
        this.foundId = foundId;
    }

    public Double getMatchScore() {
        return matchScore;
    }

    public void setMatchScore(Double matchScore) {
        this.matchScore = matchScore;
        this.matchLevel = MatchLevel.fromScore(matchScore != null ? matchScore : 0.0);
    }

    public MatchLevel getMatchLevel() {
        return matchLevel;
    }

    public void setMatchLevel(MatchLevel matchLevel) {
        this.matchLevel = matchLevel;
    }

    public Boolean getAdminReviewed() {
        return adminReviewed;
    }

    public void setAdminReviewed(Boolean adminReviewed) {
        this.adminReviewed = adminReviewed;
    }

    public LocalDateTime getMatchedAt() {
        return matchedAt;
    }

    public void setMatchedAt(LocalDateTime matchedAt) {
        this.matchedAt = matchedAt;
    }

    @Override
    public String toString() {
        return generateSummary();
    }
}
