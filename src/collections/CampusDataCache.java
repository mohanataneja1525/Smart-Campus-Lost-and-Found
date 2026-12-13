package collections;

import models.CampusItem;
import models.Claim;
import models.ClaimStatus;
import models.FoundItem;
import models.LostItem;
import models.MatchResult;
import models.Notification;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Centralized Java Collections cache and analytics helper (Lectures 16-25).
 * Each collection is selected for a concrete application responsibility:
 *  - ArrayList: ordered item storage for display
 *  - HashMap: O(1) lookup by itemId
 *  - HashSet: deduplicating active report signatures
 *  - LinkedHashSet: preserving unique categories in insertion order
 *  - TreeSet: sorted unique campus locations
 *  - TreeMap: sorted category frequency statistics
 *  - LinkedHashMap: ordered dashboard summary metrics
 *  - Queue (LinkedList): FIFO pending ownership claim verification queue
 *  - Deque (ArrayDeque): bounded recent activity feed
 *  - PriorityQueue: retrieving highest-scoring matches first
 *  - LinkedList: notification history
 *  - Iterator & Collections utilities: safe pruning, sort, reverse, frequency, max
 */
public class CampusDataCache {

    private static final int MAX_ACTIVITY_ENTRIES = 50;

    private final List<LostItem> lostItems = new ArrayList<>();
    private final List<FoundItem> foundItems = new ArrayList<>();
    private final Map<Integer, LostItem> lostById = new HashMap<>();
    private final Map<Integer, FoundItem> foundById = new HashMap<>();

    private final Set<String> activeReportKeys = new HashSet<>();
    private final Set<String> categories = new LinkedHashSet<>(Arrays.asList(
            "Wallet", "ID Card", "Electronics", "Books", "Keys", "Clothing", "Accessories", "Other"
    ));
    private final TreeSet<String> sortedLocations = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    private final Queue<Claim> pendingClaimsQueue = new LinkedList<>();
    private final Deque<String> recentActivities = new ArrayDeque<>();
    private final LinkedList<Notification> notificationHistory = new LinkedList<>();
    private final PriorityQueue<MatchResult> matchPriorityQueue = new PriorityQueue<>();

    /** Comparator sorting CampusItems by category alphabetically, then newest date. */
    public static final Comparator<CampusItem> BY_CATEGORY_THEN_DATE =
            Comparator.comparing(CampusItem::getCategory, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(CampusItem::compareTo);

    /** Comparator sorting CampusItems alphabetically by itemName. */
    public static final Comparator<CampusItem> BY_NAME =
            Comparator.comparing(CampusItem::getItemName, String.CASE_INSENSITIVE_ORDER);

    public synchronized void refreshItems(List<LostItem> lostList, List<FoundItem> foundList) {
        lostItems.clear();
        foundItems.clear();
        lostById.clear();
        foundById.clear();
        activeReportKeys.clear();
        sortedLocations.clear();

        if (lostList != null) {
            for (LostItem item : lostList) {
                lostItems.add(item);
                lostById.put(item.getItemId(), item);
                indexItemMetadata(item, "LOST");
            }
        }
        if (foundList != null) {
            for (FoundItem item : foundList) {
                foundItems.add(item);
                foundById.put(item.getItemId(), item);
                indexItemMetadata(item, "FOUND");
            }
        }
        Collections.sort(lostItems);
        Collections.sort(foundItems);
    }

    private void indexItemMetadata(CampusItem item, String prefix) {
        if (item.getCategory() != null && !item.getCategory().trim().isEmpty()) {
            categories.add(item.getCategory().trim());
        }
        if (item.getLocation() != null && !item.getLocation().trim().isEmpty()) {
            sortedLocations.add(item.getLocation().trim());
        }
        String key = prefix + ":" + item.getUserId() + ":"
                + String.valueOf(item.getItemName()).trim().toLowerCase() + ":"
                + item.getEventDate();
        activeReportKeys.add(key);
    }

    public synchronized void refreshPendingClaims(List<Claim> claims) {
        pendingClaimsQueue.clear();
        if (claims != null) {
            for (Claim claim : claims) {
                if (claim.getStatus() == ClaimStatus.PENDING) {
                    pendingClaimsQueue.offer(claim);
                }
            }
        }
    }

    public synchronized void refreshMatches(List<MatchResult> matches) {
        matchPriorityQueue.clear();
        if (matches != null) {
            matchPriorityQueue.addAll(matches);
        }
    }

    public synchronized void refreshNotifications(List<Notification> notifications) {
        notificationHistory.clear();
        if (notifications != null) {
            notificationHistory.addAll(notifications);
        }
    }

    public synchronized void recordActivity(String event) {
        if (event == null || event.trim().isEmpty()) {
            return;
        }
        recentActivities.addFirst(event.trim());
        while (recentActivities.size() > MAX_ACTIVITY_ENTRIES) {
            recentActivities.removeLast();
        }
    }

    /**
     * Demonstrates Iterator.remove() to safely prune low-confidence matches below a threshold.
     */
    public synchronized int pruneMatchesBelowThreshold(List<MatchResult> matches, double minScore) {
        if (matches == null) {
            return 0;
        }
        int removed = 0;
        Iterator<MatchResult> it = matches.iterator();
        while (it.hasNext()) {
            MatchResult current = it.next();
            if (current.getMatchScore() == null || current.getMatchScore() < minScore) {
                it.remove();
                removed++;
            }
        }
        return removed;
    }

    /**
     * Computes sorted category frequency counts across both lost and found items using TreeMap.
     */
    public synchronized TreeMap<String, Integer> getCategoryCounts() {
        TreeMap<String, Integer> counts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        List<String> allCategoryOccurrences = new ArrayList<>();
        for (LostItem item : lostItems) {
            allCategoryOccurrences.add(item.getCategory());
        }
        for (FoundItem item : foundItems) {
            allCategoryOccurrences.add(item.getCategory());
        }
        for (String cat : new LinkedHashSet<>(allCategoryOccurrences)) {
            counts.put(cat, Collections.frequency(allCategoryOccurrences, cat));
        }
        return counts;
    }

    /**
     * Returns dashboard summary metrics in deterministic insertion order using LinkedHashMap.
     */
    public synchronized LinkedHashMap<String, Object> getDashboardSummary() {
        LinkedHashMap<String, Object> summary = new LinkedHashMap<>();
        summary.put("Total Lost Items", Integer.valueOf(lostItems.size()));
        summary.put("Total Found Items", Integer.valueOf(foundItems.size()));
        summary.put("Pending Claims", Integer.valueOf(pendingClaimsQueue.size()));
        summary.put("Active Match Candidates", Integer.valueOf(matchPriorityQueue.size()));
        summary.put("Unique Categories", Integer.valueOf(categories.size()));
        summary.put("Unique Locations", Integer.valueOf(sortedLocations.size()));

        MatchResult topMatch = matchPriorityQueue.peek();
        summary.put("Highest Match Score", topMatch != null ? topMatch.getMatchScore() : Double.valueOf(0.0));
        return summary;
    }

    /**
     * Uses Collections.max with MatchResult's natural ordering (note: natural compareTo is descending,
     * so minimum in descending order is the highest score; Comparator.comparingDouble finds max directly).
     */
    public synchronized MatchResult getHighestScoringMatch(List<MatchResult> matches) {
        if (matches == null || matches.isEmpty()) {
            return null;
        }
        return Collections.max(matches, Comparator.comparingDouble(
                m -> m.getMatchScore() != null ? m.getMatchScore() : 0.0));
    }

    /** Returns items in reverse chronological order using Collections.reverse(). */
    public synchronized List<LostItem> getLostItemsOldestFirst() {
        List<LostItem> copy = new ArrayList<>(lostItems);
        Collections.sort(copy);
        Collections.reverse(copy);
        return copy;
    }

    public synchronized LostItem getLostFromCache(int lostId) {
        return lostById.get(lostId);
    }

    public synchronized FoundItem getFoundFromCache(int foundId) {
        return foundById.get(foundId);
    }

    public synchronized List<LostItem> getCachedLostItems() {
        return new ArrayList<>(lostItems);
    }

    public synchronized List<FoundItem> getCachedFoundItems() {
        return new ArrayList<>(foundItems);
    }

    public synchronized Set<String> getCategories() {
        return new LinkedHashSet<>(categories);
    }

    public synchronized TreeSet<String> getSortedLocations() {
        return new TreeSet<>(sortedLocations);
    }

    public synchronized Set<String> getActiveReportKeys() {
        return new HashSet<>(activeReportKeys);
    }

    public synchronized Claim peekNextPendingClaim() {
        return pendingClaimsQueue.peek();
    }

    public synchronized List<Claim> getPendingClaimsSnapshot() {
        return new ArrayList<>(pendingClaimsQueue);
    }

    public synchronized List<MatchResult> getTopMatches(int limit) {
        PriorityQueue<MatchResult> copy = new PriorityQueue<>(matchPriorityQueue);
        List<MatchResult> top = new ArrayList<>();
        while (!copy.isEmpty() && top.size() < limit) {
            top.add(copy.poll());
        }
        return top;
    }

    public synchronized List<String> getRecentActivities() {
        return new ArrayList<>(recentActivities);
    }

    public synchronized LinkedList<Notification> getNotificationHistory() {
        return new LinkedList<>(notificationHistory);
    }
}
