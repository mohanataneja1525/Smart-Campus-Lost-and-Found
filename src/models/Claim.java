package models;

import java.time.LocalDateTime;

/**
 * Represents an ownership claim submitted by a student for a FoundItem.
 * Compulsory Admin verification is enforced via Verifiable.
 */
public class Claim implements Verifiable, Reportable {

    private int claimId;
    private Integer lostId;
    private int foundId;
    private int claimantId;
    private String proofDescription;
    private ClaimStatus status;
    private Integer reviewedBy;
    private String reviewNotes;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;

    public Claim() {
        this.status = ClaimStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public Claim(Integer lostId, int foundId, int claimantId, String proofDescription) {
        this();
        this.lostId = lostId;
        this.foundId = foundId;
        this.claimantId = claimantId;
        this.proofDescription = proofDescription;
    }

    public Claim(int claimId, Integer lostId, int foundId, int claimantId,
                 String proofDescription, ClaimStatus status, Integer reviewedBy,
                 String reviewNotes, LocalDateTime createdAt, LocalDateTime reviewedAt) {
        this.claimId = claimId;
        this.lostId = lostId;
        this.foundId = foundId;
        this.claimantId = claimantId;
        this.proofDescription = proofDescription;
        this.status = status;
        this.reviewedBy = reviewedBy;
        this.reviewNotes = reviewNotes;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
        this.reviewedAt = reviewedAt;
    }

    @Override
    public boolean isVerified() {
        return status == ClaimStatus.APPROVED;
    }

    @Override
    public void markVerified(int adminUserId, String notes) {
        this.status = ClaimStatus.APPROVED;
        this.reviewedBy = adminUserId;
        this.reviewNotes = notes;
        this.reviewedAt = LocalDateTime.now();
    }

    public void markRejected(int adminUserId, String notes) {
        this.status = ClaimStatus.REJECTED;
        this.reviewedBy = adminUserId;
        this.reviewNotes = notes;
        this.reviewedAt = LocalDateTime.now();
    }

    @Override
    public String getReportType() {
        return "CLAIM";
    }

    @Override
    public String generateSummary() {
        return String.format("Claim #%d | Found#%d | Claimant#%d | Status: %s",
                claimId, foundId, claimantId, status);
    }

    public int getClaimId() {
        return claimId;
    }

    public void setClaimId(int claimId) {
        this.claimId = claimId;
    }

    public Integer getLostId() {
        return lostId;
    }

    public void setLostId(Integer lostId) {
        this.lostId = lostId;
    }

    public int getFoundId() {
        return foundId;
    }

    public void setFoundId(int foundId) {
        this.foundId = foundId;
    }

    public int getClaimantId() {
        return claimantId;
    }

    public void setClaimantId(int claimantId) {
        this.claimantId = claimantId;
    }

    public String getProofDescription() {
        return proofDescription;
    }

    public void setProofDescription(String proofDescription) {
        this.proofDescription = proofDescription;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    public void setStatus(ClaimStatus status) {
        this.status = status;
    }

    public Integer getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(Integer reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public String getReviewNotes() {
        return reviewNotes;
    }

    public void setReviewNotes(String reviewNotes) {
        this.reviewNotes = reviewNotes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    @Override
    public String toString() {
        return generateSummary();
    }
}
