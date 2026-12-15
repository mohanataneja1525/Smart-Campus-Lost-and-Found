package services;

import collections.CampusDataCache;
import dao.ClaimDAO;
import dao.FoundItemDAO;
import dao.LostItemDAO;
import dao.MatchDAO;
import dao.NotificationDAO;
import dao.UserDAO;
import exceptions.InvalidClaimException;
import exceptions.InvalidItemException;
import exceptions.StorageException;
import exceptions.UserNotFoundException;
import generics.ServiceResponse;
import models.AdminClaimReviewData;
import models.Claim;
import models.ClaimOwnershipDetails;
import models.ClaimStatus;
import models.FoundItem;
import models.ItemStatus;
import models.LostItem;
import models.MatchResult;
import models.Notification;
import models.User;
import utilities.ValidationUtil;

import java.util.List;

/**
 * Enforces student ownership claim submission and compulsory Admin verification workflow.
 */
public class ClaimService {

    private final ClaimDAO claimDAO;
    private final FoundItemDAO foundItemDAO;
    private final LostItemDAO lostItemDAO;
    private final MatchDAO matchDAO;
    private final NotificationDAO notificationDAO;
    private final UserDAO userDAO;
    private final CampusDataCache cache;

    public ClaimService() {
        this(new ClaimDAO(), new FoundItemDAO(), new LostItemDAO(),
                new MatchDAO(), new NotificationDAO(), new UserDAO(), new CampusDataCache());
    }

    public ClaimService(ClaimDAO claimDAO, FoundItemDAO foundItemDAO, LostItemDAO lostItemDAO,
                        MatchDAO matchDAO, NotificationDAO notificationDAO, CampusDataCache cache) {
        this(claimDAO, foundItemDAO, lostItemDAO, matchDAO, notificationDAO, new UserDAO(), cache);
    }

    public ClaimService(ClaimDAO claimDAO, FoundItemDAO foundItemDAO, LostItemDAO lostItemDAO,
                        MatchDAO matchDAO, NotificationDAO notificationDAO, UserDAO userDAO,
                        CampusDataCache cache) {
        this.claimDAO = claimDAO;
        this.foundItemDAO = foundItemDAO;
        this.lostItemDAO = lostItemDAO;
        this.matchDAO = matchDAO;
        this.notificationDAO = notificationDAO;
        this.userDAO = userDAO;
        this.cache = cache;
    }

    /**
     * Submits a PENDING ownership claim by a Student.
     */
    public ServiceResponse<Claim> submitClaim(User currentUser, Integer lostId,
                                              int foundId, String proofDescription)
            throws InvalidClaimException, StorageException {
        if (currentUser == null) {
            throw new InvalidClaimException("You must be logged in to submit a claim.");
        }
        if (currentUser.canVerifyClaims()) {
            throw new InvalidClaimException("Admins verify claims and cannot submit student ownership claims.");
        }
        ValidationUtil.validateClaimProof(proofDescription);

        FoundItem foundItem = foundItemDAO.findById(foundId);
        if (foundItem == null) {
            throw new InvalidClaimException("Found item #" + foundId + " does not exist.");
        }
        if (foundItem.getStatus() == ItemStatus.RETURNED) {
            throw new InvalidClaimException("Found item #" + foundId + " has already been returned.");
        }
        if (foundItem.getUserId() == currentUser.getUserId()) {
            throw new InvalidClaimException("You cannot submit an ownership claim on an item you reported as found.");
        }
        if (lostId != null) {
            if (lostId <= 0) {
                throw new InvalidClaimException("Linked lost item ID must be a positive integer.");
            }
            LostItem lostItem = lostItemDAO.findById(lostId);
            if (lostItem == null) {
                throw new InvalidClaimException("Linked lost item #" + lostId + " does not exist.");
            }
            if (lostItem.getUserId() != currentUser.getUserId()) {
                throw new InvalidClaimException("You can only link your own lost item report to a claim.");
            }
        }

        Claim claim = new Claim(lostId, foundId, currentUser.getUserId(), proofDescription.trim());
        int claimId = claimDAO.insert(claim);
        claim.setClaimId(claimId);

        // Notify the finder if someone else found it
        if (foundItem.getUserId() != currentUser.getUserId()) {
            notificationDAO.insert(new Notification(
                    foundItem.getUserId(),
                    "A student submitted Claim #" + claimId + " for found item '"
                            + foundItem.getItemName() + "'. Pending Admin verification."));
        }
        syncClaimCache();
        cache.recordActivity("Claim #" + claimId + " submitted for Found #" + foundId);
        return ServiceResponse.ok("Ownership claim #" + claimId + " submitted for Admin verification.", claim);
    }

    /**
     * Enforces compulsory Admin verification to approve or reject a PENDING claim.
     * Approved claims mark the FoundItem (and linked LostItem) as RETURNED and
     * auto-close any competing PENDING claims on the same FoundItem.
     */
    public ServiceResponse<Claim> verifyClaim(User adminUser, int claimId,
                                              boolean approve, String reviewNotes)
            throws InvalidClaimException, InvalidItemException, StorageException {
        if (adminUser == null || !adminUser.canVerifyClaims()) {
            throw new InvalidClaimException("Access denied: Only an Admin can verify ownership claims.");
        }
        Claim claim = claimDAO.findById(claimId);
        if (claim == null) {
            throw new InvalidClaimException("Claim #" + claimId + " not found.");
        }
        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw new InvalidClaimException("Claim #" + claimId + " has already been reviewed ("
                    + claim.getStatus() + ").");
        }
        if (approve) {
            FoundItem foundItem = foundItemDAO.findById(claim.getFoundId());
            if (foundItem == null) {
                throw new InvalidClaimException("Found item #" + claim.getFoundId() + " no longer exists.");
            }
            if (foundItem.getStatus() == ItemStatus.RETURNED) {
                throw new InvalidClaimException("Found item #" + claim.getFoundId()
                        + " has already been returned to a verified owner.");
            }
        }

        ClaimStatus targetStatus = approve ? ClaimStatus.APPROVED : ClaimStatus.REJECTED;
        boolean updated = claimDAO.updateVerification(claimId, targetStatus, adminUser.getUserId(), reviewNotes);
        if (!updated) {
            throw new InvalidClaimException("Could not update Claim #" + claimId + ".");
        }

        if (approve) {
            claim.markVerified(adminUser.getUserId(), reviewNotes);
            foundItemDAO.updateStatus(claim.getFoundId(), ItemStatus.RETURNED);
            if (claim.getLostId() != null && claim.getLostId() > 0) {
                lostItemDAO.updateStatus(claim.getLostId(), ItemStatus.RETURNED);
                MatchResult match = matchDAO.findByLostAndFound(claim.getLostId(), claim.getFoundId());
                if (match != null && match.getMatchId() != null) {
                    matchDAO.markReviewed(match.getMatchId(), true);
                }
            }
            notificationDAO.insert(new Notification(
                    claim.getClaimantId(),
                    "Claim #" + claimId + " APPROVED! Please collect Found Item #"
                            + claim.getFoundId() + " (" + safeNotes(reviewNotes) + ")."));

            // Auto-close any competing PENDING claims on the same FoundItem
            for (Claim other : claimDAO.findByFoundId(claim.getFoundId())) {
                if (other.getClaimId() != claimId && other.getStatus() == ClaimStatus.PENDING) {
                    String autoReason = "Auto-closed: Found Item #" + claim.getFoundId()
                            + " was returned via approved Claim #" + claimId;
                    claimDAO.updateVerification(other.getClaimId(), ClaimStatus.REJECTED,
                            adminUser.getUserId(), autoReason);
                    notificationDAO.insert(new Notification(
                            other.getClaimantId(),
                            "Claim #" + other.getClaimId() + " was closed: " + autoReason + "."));
                }
            }
        } else {
            claim.markRejected(adminUser.getUserId(), reviewNotes);
            notificationDAO.insert(new Notification(
                    claim.getClaimantId(),
                    "Claim #" + claimId + " was REJECTED by Admin. Reason: " + safeNotes(reviewNotes)));
        }

        syncClaimCache();
        cache.recordActivity("Admin verified Claim #" + claimId + " -> " + targetStatus);
        return ServiceResponse.ok("Claim #" + claimId + " marked as " + targetStatus + ".", claim);
    }

    /**
     * Validates and submits structured ownership questionnaire answers as a PENDING claim.
     */
    public ServiceResponse<Claim> submitStructuredClaim(User currentUser, Integer lostId,
                                                        int foundId, ClaimOwnershipDetails details)
            throws InvalidClaimException, StorageException {
        if (details == null) {
            throw new InvalidClaimException("Ownership verification answers are required.");
        }
        if (details.getItemColor() == null || details.getItemColor().trim().isEmpty()) {
            throw new InvalidClaimException("Item colour is required.");
        }
        if (details.getDistinctiveFeatures() == null || details.getDistinctiveFeatures().trim().length() < 5) {
            throw new InvalidClaimException("Please provide distinctive identifying features (at least 5 characters).");
        }
        if (details.getLostDateAndPlace() == null || details.getLostDateAndPlace().trim().isEmpty()) {
            throw new InvalidClaimException("Approximate date and place where the item was lost is required.");
        }
        return submitClaim(currentUser, lostId, foundId, details.toFormattedProofText());
    }

    /**
     * Role-enforced claim listing: Admins see all claims; Students see only their own claims.
     */
    public List<Claim> getClaimsForUser(User requester) throws InvalidClaimException {
        if (requester == null) {
            throw new InvalidClaimException("Authentication is required to view claims.");
        }
        if (requester.canVerifyClaims()) {
            return claimDAO.findAll();
        }
        return claimDAO.findByClaimantId(requester.getUserId());
    }

    /**
     * Role-enforced single claim retrieval: prevents a student from viewing another student's claim.
     */
    public Claim getClaimByIdForUser(User requester, int claimId)
            throws InvalidClaimException, StorageException {
        if (requester == null) {
            throw new InvalidClaimException("Authentication is required to view claim details.");
        }
        Claim claim = claimDAO.findById(claimId);
        if (claim == null) {
            return null;
        }
        if (!requester.canVerifyClaims() && claim.getClaimantId() != requester.getUserId()) {
            throw new InvalidClaimException("Access denied: You cannot access another student's private claim.");
        }
        return claim;
    }

    /**
     * Admin-only bundle pairing a claim with complete confidential FoundItem details
     * and claimant info for side-by-side verification.
     */
    public AdminClaimReviewData getAdminClaimReviewData(User adminUser, int claimId)
            throws InvalidClaimException, StorageException {
        if (adminUser == null || !adminUser.canVerifyClaims()) {
            throw new InvalidClaimException(
                    "Access denied: Only authorized Admins can view full claim verification details.");
        }
        Claim claim = claimDAO.findById(claimId);
        if (claim == null) {
            throw new InvalidClaimException("Claim #" + claimId + " not found.");
        }
        FoundItem fullFound = foundItemDAO.findById(claim.getFoundId());
        LostItem linkedLost = (claim.getLostId() != null && claim.getLostId() > 0)
                ? lostItemDAO.findById(claim.getLostId())
                : null;
        User claimant = null;
        try {
            claimant = userDAO.findById(claim.getClaimantId());
        } catch (UserNotFoundException ignored) {
            // Keep null if claimant record unavailable
        }
        return new AdminClaimReviewData(claim, fullFound, linkedLost, claimant);
    }

    public List<Claim> getPendingClaims() {
        List<Claim> pending = claimDAO.findByStatus(ClaimStatus.PENDING);
        cache.refreshPendingClaims(pending);
        return pending;
    }

    public List<Claim> getAllClaims() {
        return claimDAO.findAll();
    }

    public List<Claim> getClaimsByUser(int userId) {
        return claimDAO.findByClaimantId(userId);
    }

    public List<Notification> getUserNotifications(int userId) {
        List<Notification> list = notificationDAO.findByUserId(userId);
        cache.refreshNotifications(list);
        return list;
    }

    public List<Notification> getUnreadNotifications(int userId) {
        return notificationDAO.findUnreadByUserId(userId);
    }

    public boolean markNotificationAsRead(int notificationId) throws StorageException {
        return notificationDAO.markAsRead(notificationId);
    }

    public int markAllNotificationsAsRead(int userId) throws StorageException {
        return notificationDAO.markAllAsRead(userId);
    }

    private void syncClaimCache() {
        cache.refreshPendingClaims(claimDAO.findByStatus(ClaimStatus.PENDING));
    }

    private String safeNotes(String notes) {
        return (notes == null || notes.trim().isEmpty()) ? "Verified at security desk" : notes.trim();
    }
}
