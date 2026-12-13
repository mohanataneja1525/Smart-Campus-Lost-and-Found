package services;

import collections.CampusDataCache;
import dao.FoundItemDAO;
import dao.LostItemDAO;
import dao.MatchDAO;
import exceptions.InvalidItemException;
import exceptions.StorageException;
import models.FoundItem;
import models.ItemStatus;
import models.LostItem;
import models.MatchLevel;
import models.MatchResult;
import models.PublicFoundItemView;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Smart Matching Engine implementing a transparent 100-point scoring algorithm:
 *  - Category match        : up to 30 points
 *  - Item name similarity  : up to 25 points
 *  - Location similarity   : up to 25 points
 *  - Date proximity        : up to 20 points
 *
 * Matching percentages are advisory only; compulsory Admin verification is required
 * before ownership is established.
 */
public class MatchingService {

    public static final double WEIGHT_CATEGORY = 30.0;
    public static final double WEIGHT_NAME = 25.0;
    public static final double WEIGHT_LOCATION = 25.0;
    public static final double WEIGHT_DATE = 20.0;
    public static final double MIN_PERSIST_SCORE = 30.0;

    private final LostItemDAO lostItemDAO;
    private final FoundItemDAO foundItemDAO;
    private final MatchDAO matchDAO;
    private final CampusDataCache cache;

    public MatchingService() {
        this(new LostItemDAO(), new FoundItemDAO(), new MatchDAO(), new CampusDataCache());
    }

    public MatchingService(LostItemDAO lostItemDAO, FoundItemDAO foundItemDAO,
                           MatchDAO matchDAO, CampusDataCache cache) {
        this.lostItemDAO = lostItemDAO;
        this.foundItemDAO = foundItemDAO;
        this.matchDAO = matchDAO;
        this.cache = cache;
    }

    /**
     * Overloaded scoring method using default description keyword boost enabled.
     */
    public double calculateScore(LostItem lost, FoundItem found) {
        return calculateScore(lost, found, true);
    }

    /**
     * Computes a 0-100 matching percentage between a LostItem and FoundItem
     * using String comparison, token overlap, and date proximity.
     */
    public double calculateScore(LostItem lost, FoundItem found, boolean includeDescriptionBoost) {
        if (lost == null || found == null) {
            return 0.0;
        }
        double categoryScore = scoreCategory(lost.getCategory(), found.getCategory());
        double nameScore = scoreName(lost, found, includeDescriptionBoost);
        double locationScore = scoreLocation(lost.getLocation(), found.getLocation());
        double dateScore = scoreDate(lost.getEventDate(), found.getEventDate());

        double total = categoryScore + nameScore + locationScore + dateScore;
        return Math.round(Math.min(100.0, total) * 10.0) / 10.0;
    }

    /**
     * Builds a human-readable score breakdown using StringBuilder for UI & viva display.
     */
    public String explainScore(LostItem lost, FoundItem found) {
        double cat = scoreCategory(lost.getCategory(), found.getCategory());
        double name = scoreName(lost, found, true);
        double loc = scoreLocation(lost.getLocation(), found.getLocation());
        double date = scoreDate(lost.getEventDate(), found.getEventDate());
        double total = Math.round(Math.min(100.0, cat + name + loc + date) * 10.0) / 10.0;

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Category: %.1f/30 | ", cat));
        sb.append(String.format("Name: %.1f/25 | ", name));
        sb.append(String.format("Location: %.1f/25 | ", loc));
        sb.append(String.format("Date: %.1f/20 => ", date));
        sb.append(String.format("Total: %.1f%% (%s)", total, MatchLevel.fromScore(total)));
        return sb.toString();
    }

    /**
     * Student-safe match explanation using only PublicFoundItemView fields and the persisted score.
     * Never reveals confidential FoundItem descriptions or storage clues.
     */
    public String explainPublicMatch(LostItem lost, PublicFoundItemView publicFound, MatchResult match) {
        StringBuilder sb = new StringBuilder();
        sb.append("Lost #").append(lost != null ? lost.getItemId() : "?")
                .append(": ").append(lost != null ? lost.getItemName() : "-").append("\n");
        sb.append("Found #").append(publicFound != null ? publicFound.getFoundId() : "?")
                .append(": ").append(publicFound != null ? publicFound.getItemName() : "-")
                .append(" (").append(publicFound != null ? publicFound.getCategory() : "-").append(")\n");
        sb.append("Approximate Found Area: ")
                .append(publicFound != null ? publicFound.getApproximateLocation() : "-").append("\n");
        sb.append("Date Found: ")
                .append(publicFound != null ? publicFound.getFoundDate() : "-").append("\n\n");
        if (match != null) {
            sb.append(String.format("Smart Match Score: %.1f%% (%s)%n",
                    match.getMatchScore(), match.getMatchLevel()));
        }
        sb.append("Note: Exact item descriptions and storage details are confidential. Submit a claim so an Admin can verify ownership.");
        return sb.toString();
    }

    /**
     * Runs smart matching for one LostItem against all active FoundItems and persists candidates.
     */
    public List<MatchResult> runMatchingForLostItem(int lostId)
            throws InvalidItemException, StorageException {
        LostItem lost = lostItemDAO.findById(lostId);
        if (lost == null) {
            throw new InvalidItemException("Lost item #" + lostId + " not found.");
        }
        List<FoundItem> activeFound = getActiveFoundItems();
        List<MatchResult> results = new ArrayList<>();

        for (FoundItem found : activeFound) {
            MatchResult candidate = evaluateAndPersistPair(lost, found);
            if (candidate != null) {
                results.add(candidate);
            }
        }
        Collections.sort(results);
        cache.refreshMatches(matchDAO.findAll());
        return results;
    }

    /**
     * Runs smart matching for one FoundItem against all active LostItems and persists candidates.
     */
    public List<MatchResult> runMatchingForFoundItem(int foundId)
            throws InvalidItemException, StorageException {
        FoundItem found = foundItemDAO.findById(foundId);
        if (found == null) {
            throw new InvalidItemException("Found item #" + foundId + " not found.");
        }
        List<LostItem> activeLost = getActiveLostItems();
        List<MatchResult> results = new ArrayList<>();

        for (LostItem lost : activeLost) {
            MatchResult candidate = evaluateAndPersistPair(lost, found);
            if (candidate != null) {
                results.add(candidate);
            }
        }
        Collections.sort(results);
        cache.refreshMatches(matchDAO.findAll());
        return results;
    }

    /**
     * Compares all active LostItems against all active FoundItems and stores qualifying matches.
     */
    public List<MatchResult> runFullMatching() throws InvalidItemException, StorageException {
        List<LostItem> activeLost = getActiveLostItems();
        List<FoundItem> activeFound = getActiveFoundItems();
        List<MatchResult> results = new ArrayList<>();

        for (LostItem lost : activeLost) {
            for (FoundItem found : activeFound) {
                MatchResult candidate = evaluateAndPersistPair(lost, found);
                if (candidate != null) {
                    results.add(candidate);
                }
            }
        }
        Collections.sort(results);
        cache.refreshMatches(matchDAO.findAll());
        cache.recordActivity("Smart matching completed (" + results.size() + " candidate(s))");
        return results;
    }

    public List<MatchResult> getAllMatches() {
        List<MatchResult> matches = matchDAO.findAll();
        cache.refreshMatches(matches);
        return matches;
    }

    public List<MatchResult> getMatchesForLostItem(int lostId) {
        return matchDAO.findByLostId(lostId);
    }

    public List<MatchResult> getMatchesForFoundItem(int foundId) {
        return matchDAO.findByFoundId(foundId);
    }

    private MatchResult evaluateAndPersistPair(LostItem lost, FoundItem found)
            throws InvalidItemException, StorageException {
        double score = calculateScore(lost, found, true);
        if (score < MIN_PERSIST_SCORE) {
            return null;
        }
        MatchResult match = new MatchResult(lost.getItemId(), found.getItemId(), score);
        matchDAO.saveOrUpdate(match);

        // Update OPEN/AVAILABLE -> MATCHED for Possible/High matches, never RETURNED without Admin
        if (score >= 50.0) {
            if (lost.getStatus() == ItemStatus.OPEN) {
                lostItemDAO.updateStatus(lost.getItemId(), ItemStatus.MATCHED);
                lost.setStatus(ItemStatus.MATCHED);
            }
            if (found.getStatus() == ItemStatus.AVAILABLE) {
                foundItemDAO.updateStatus(found.getItemId(), ItemStatus.MATCHED);
                found.setStatus(ItemStatus.MATCHED);
            }
        }
        return match;
    }

    private List<LostItem> getActiveLostItems() {
        List<LostItem> active = new ArrayList<>();
        for (LostItem item : lostItemDAO.findAll()) {
            if (item.getStatus() == ItemStatus.OPEN || item.getStatus() == ItemStatus.MATCHED) {
                active.add(item);
            }
        }
        return active;
    }

    private List<FoundItem> getActiveFoundItems() {
        List<FoundItem> active = new ArrayList<>();
        for (FoundItem item : foundItemDAO.findAll()) {
            if (item.getStatus() == ItemStatus.AVAILABLE || item.getStatus() == ItemStatus.MATCHED) {
                active.add(item);
            }
        }
        return active;
    }

    private double scoreCategory(String catA, String catB) {
        if (catA == null || catB == null) {
            return 0.0;
        }
        String a = catA.trim();
        String b = catB.trim();
        if (a.equalsIgnoreCase(b)) {
            return WEIGHT_CATEGORY;
        }
        if (a.toLowerCase().contains(b.toLowerCase()) || b.toLowerCase().contains(a.toLowerCase())) {
            return 15.0;
        }
        return 0.0;
    }

    private double scoreName(LostItem lost, FoundItem found, boolean includeDescriptionBoost) {
        String nameA = normalize(lost.getItemName());
        String nameB = normalize(found.getItemName());
        if (nameA.isEmpty() || nameB.isEmpty()) {
            return 0.0;
        }
        if (nameA.equalsIgnoreCase(nameB)) {
            return WEIGHT_NAME;
        }
        double score = 0.0;
        if (nameA.contains(nameB) || nameB.contains(nameA)) {
            score = 20.0;
        } else {
            double overlap = jaccardTokenOverlap(nameA, nameB);
            score = overlap * WEIGHT_NAME;
        }
        if (includeDescriptionBoost && score < WEIGHT_NAME) {
            double descOverlap = jaccardTokenOverlap(
                    normalize(lost.getDescription()),
                    normalize(found.getDescription()));
            score = Math.min(WEIGHT_NAME, score + (descOverlap * 10.0));
        }
        return score;
    }

    private double scoreLocation(String locA, String locB) {
        String a = normalize(locA);
        String b = normalize(locB);
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        if (a.equalsIgnoreCase(b)) {
            return WEIGHT_LOCATION;
        }
        if (a.contains(b) || b.contains(a)) {
            return 18.0;
        }
        return jaccardTokenOverlap(a, b) * 20.0;
    }

    private double scoreDate(LocalDate lostDate, LocalDate foundDate) {
        if (lostDate == null || foundDate == null) {
            return 0.0;
        }
        long diffDays = Math.abs(ChronoUnit.DAYS.between(lostDate, foundDate));
        if (diffDays == 0) {
            return WEIGHT_DATE;
        }
        if (diffDays <= 2) {
            return 16.0;
        }
        if (diffDays <= 5) {
            return 12.0;
        }
        if (diffDays <= 10) {
            return 6.0;
        }
        return 0.0;
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.trim().toLowerCase().replaceAll("[^a-z0-9\\s]", " ").replaceAll("\\s+", " ").trim();
    }

    private double jaccardTokenOverlap(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        Set<String> tokensA = new HashSet<>(Arrays.asList(a.split("\\s+")));
        Set<String> tokensB = new HashSet<>(Arrays.asList(b.split("\\s+")));
        Set<String> union = new HashSet<>(tokensA);
        union.addAll(tokensB);
        if (union.isEmpty()) {
            return 0.0;
        }
        int intersection = 0;
        for (String token : tokensA) {
            if (tokensB.contains(token)) {
                intersection++;
            }
        }
        return (double) intersection / union.size();
    }
}
