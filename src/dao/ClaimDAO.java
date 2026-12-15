package dao;

import exceptions.InvalidClaimException;
import exceptions.StorageException;
import models.Claim;
import models.ClaimStatus;
import utilities.ValidationUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * File-backed Data Access Object for ownership claims and Admin verification updates.
 */
public class ClaimDAO extends BaseDAO {

    private final List<Claim> claims = new ArrayList<>();
    private int nextId = 1;

    public ClaimDAO() {
        this(DEFAULT_STORE_DIR);
    }

    public ClaimDAO(String storageDir) {
        super(storageDir, "claims.dat");
        load();
    }

    private synchronized void load() {
        claims.clear();
        nextId = 1;
        try {
            for (String line : readAllLines()) {
                try {
                    List<String> c = splitCells(line);
                    if (c.size() < 10) {
                        System.err.println("[ClaimDAO] Skipping malformed record: " + line);
                        continue;
                    }
                    int claimId = Integer.parseInt(c.get(0));
                    Integer lostId = parseNullableInt(c.get(1));
                    int foundId = Integer.parseInt(c.get(2));
                    int claimantId = Integer.parseInt(c.get(3));
                    String proof = c.get(4);
                    ClaimStatus status = ClaimStatus.valueOf(c.get(5));
                    Integer reviewedBy = parseNullableInt(c.get(6));
                    String notes = emptyToNull(c.get(7));
                    LocalDateTime createdAt = parseDateTime(c.get(8));
                    LocalDateTime reviewedAt = parseDateTime(c.get(9));

                    claims.add(new Claim(claimId, lostId, foundId, claimantId, proof,
                            status, reviewedBy, notes, createdAt, reviewedAt));
                    if (claimId >= nextId) {
                        nextId = claimId + 1;
                    }
                } catch (Exception lineEx) {
                    System.err.println("[ClaimDAO] Skipping corrupted line: " + lineEx.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("[ClaimDAO] Failed loading claims.dat: " + e.getMessage());
        }
    }

    private void saveToFile() throws StorageException {
        List<String> lines = new ArrayList<>();
        for (Claim c : claims) {
            lines.add(joinCells(
                    String.valueOf(c.getClaimId()),
                    c.getLostId() != null ? String.valueOf(c.getLostId()) : "",
                    String.valueOf(c.getFoundId()),
                    String.valueOf(c.getClaimantId()),
                    c.getProofDescription(),
                    c.getStatus().name(),
                    c.getReviewedBy() != null ? String.valueOf(c.getReviewedBy()) : "",
                    nullableString(c.getReviewNotes()),
                    c.getCreatedAt() != null ? c.getCreatedAt().toString() : "",
                    c.getReviewedAt() != null ? c.getReviewedAt().toString() : ""
            ));
        }
        writeAllLines(lines);
    }

    public synchronized int insert(Claim claim) throws InvalidClaimException, StorageException {
        if (claim == null) {
            throw new InvalidClaimException("Claim cannot be null.");
        }
        if (claim.getFoundId() <= 0 || claim.getClaimantId() <= 0) {
            throw new InvalidClaimException("Valid found_id and claimant_id are required.");
        }
        ValidationUtil.validateClaimProof(claim.getProofDescription());

        if (hasPendingClaim(claim.getFoundId(), claim.getClaimantId())) {
            throw new InvalidClaimException(
                    "You already have a PENDING claim for Found Item #" + claim.getFoundId() + ".");
        }

        ClaimStatus initialStatus = claim.getStatus() != null ? claim.getStatus() : ClaimStatus.PENDING;
        claim.setStatus(initialStatus);
        claim.setProofDescription(claim.getProofDescription().trim());

        int id = nextId++;
        claim.setClaimId(id);
        if (claim.getCreatedAt() == null) {
            claim.setCreatedAt(LocalDateTime.now());
        }
        claims.add(claim);
        saveToFile();
        return id;
    }

    public synchronized Claim findById(int claimId) {
        for (Claim c : claims) {
            if (c.getClaimId() == claimId) {
                return c;
            }
        }
        return null;
    }

    public synchronized List<Claim> findAll() {
        List<Claim> res = new ArrayList<>(claims);
        res.sort((a, b) -> Integer.compare(b.getClaimId(), a.getClaimId()));
        return res;
    }

    public synchronized List<Claim> findByStatus(ClaimStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("ClaimStatus cannot be null.");
        }
        List<Claim> res = new ArrayList<>();
        for (Claim c : claims) {
            if (c.getStatus() == status) {
                res.add(c);
            }
        }
        return res;
    }

    public synchronized List<Claim> findByClaimantId(int claimantId) {
        List<Claim> res = new ArrayList<>();
        for (Claim c : claims) {
            if (c.getClaimantId() == claimantId) {
                res.add(c);
            }
        }
        res.sort((a, b) -> Integer.compare(b.getClaimId(), a.getClaimId()));
        return res;
    }

    public synchronized List<Claim> findByFoundId(int foundId) {
        List<Claim> res = new ArrayList<>();
        for (Claim c : claims) {
            if (c.getFoundId() == foundId) {
                res.add(c);
            }
        }
        return res;
    }

    public synchronized boolean updateVerification(int claimId, ClaimStatus newStatus,
                                                   int adminUserId, String reviewNotes)
            throws InvalidClaimException, StorageException {
        if (claimId <= 0 || adminUserId <= 0) {
            throw new InvalidClaimException("Valid claim_id and admin user_id are required.");
        }
        if (newStatus != ClaimStatus.APPROVED && newStatus != ClaimStatus.REJECTED) {
            throw new InvalidClaimException("Admin verification status must be APPROVED or REJECTED.");
        }
        Claim existing = findById(claimId);
        if (existing == null || existing.getStatus() != ClaimStatus.PENDING) {
            return false;
        }
        if (newStatus == ClaimStatus.APPROVED) {
            existing.markVerified(adminUserId, reviewNotes != null ? reviewNotes.trim() : "");
        } else {
            existing.markRejected(adminUserId, reviewNotes != null ? reviewNotes.trim() : "");
        }
        saveToFile();
        return true;
    }

    public synchronized boolean deleteById(int claimId) throws StorageException {
        for (int i = 0; i < claims.size(); i++) {
            if (claims.get(i).getClaimId() == claimId) {
                claims.remove(i);
                saveToFile();
                return true;
            }
        }
        return false;
    }

    private boolean hasPendingClaim(int foundId, int claimantId) {
        for (Claim c : claims) {
            if (c.getFoundId() == foundId && c.getClaimantId() == claimantId
                    && c.getStatus() == ClaimStatus.PENDING) {
                return true;
            }
        }
        return false;
    }
}
