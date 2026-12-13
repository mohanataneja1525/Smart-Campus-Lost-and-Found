package models;

/**
 * Admin-only verification bundle pairing a Claim with the complete confidential
 * FoundItem details, optional linked LostItem, and claimant identity.
 */
public class AdminClaimReviewData {

    private final Claim claim;
    private final FoundItem fullFoundItem;
    private final LostItem linkedLostItem;
    private final User claimant;

    public AdminClaimReviewData(Claim claim, FoundItem fullFoundItem,
                                LostItem linkedLostItem, User claimant) {
        this.claim = claim;
        this.fullFoundItem = fullFoundItem;
        this.linkedLostItem = linkedLostItem;
        this.claimant = claimant;
    }

    public Claim getClaim() {
        return claim;
    }

    public FoundItem getFullFoundItem() {
        return fullFoundItem;
    }

    public LostItem getLinkedLostItem() {
        return linkedLostItem;
    }

    public User getClaimant() {
        return claimant;
    }
}
