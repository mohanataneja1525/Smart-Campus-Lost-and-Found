package threads;

import collections.CampusDataCache;
import dao.ClaimDAO;
import dao.FoundItemDAO;
import dao.LostItemDAO;
import dao.MatchDAO;
import models.Claim;
import models.FoundItem;
import models.LostItem;
import models.MatchResult;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Consumer;

/**
 * Background task implementing Runnable (Lectures 26-33) to load dashboard statistics
 * and refresh CampusDataCache safely without blocking the caller/console thread.
 */
public class DashboardStatsTask implements Runnable {

    public static class DashboardSnapshot {
        private final List<LostItem> lostItems;
        private final List<FoundItem> foundItems;
        private final List<MatchResult> matches;
        private final List<Claim> claims;
        private final LinkedHashMap<String, Object> summary;

        public DashboardSnapshot(List<LostItem> lostItems, List<FoundItem> foundItems,
                                 List<MatchResult> matches, List<Claim> claims,
                                 LinkedHashMap<String, Object> summary) {
            this.lostItems = lostItems;
            this.foundItems = foundItems;
            this.matches = matches;
            this.claims = claims;
            this.summary = summary;
        }

        public List<LostItem> getLostItems() {
            return lostItems;
        }

        public List<FoundItem> getFoundItems() {
            return foundItems;
        }

        public List<MatchResult> getMatches() {
            return matches;
        }

        public List<Claim> getClaims() {
            return claims;
        }

        public LinkedHashMap<String, Object> getSummary() {
            return summary;
        }
    }

    private final LostItemDAO lostItemDAO;
    private final FoundItemDAO foundItemDAO;
    private final MatchDAO matchDAO;
    private final ClaimDAO claimDAO;
    private final CampusDataCache cache;
    private final Consumer<DashboardSnapshot> onLoaded;
    private final Consumer<Exception> onError;

    private volatile DashboardSnapshot snapshot;

    public DashboardStatsTask(LostItemDAO lostItemDAO, FoundItemDAO foundItemDAO,
                              MatchDAO matchDAO, ClaimDAO claimDAO, CampusDataCache cache,
                              Consumer<DashboardSnapshot> onLoaded, Consumer<Exception> onError) {
        this.lostItemDAO = lostItemDAO;
        this.foundItemDAO = foundItemDAO;
        this.matchDAO = matchDAO;
        this.claimDAO = claimDAO;
        this.cache = cache;
        this.onLoaded = onLoaded;
        this.onError = onError;
    }

    public DashboardSnapshot getSnapshot() {
        return snapshot;
    }

    @Override
    public void run() {
        try {
            if (Thread.currentThread().isInterrupted()) {
                return;
            }
            List<LostItem> lost = lostItemDAO.findAll();
            List<FoundItem> found = foundItemDAO.findAll();
            List<MatchResult> matches = matchDAO.findAll();
            List<Claim> claims = claimDAO.findAll();

            cache.refreshItems(lost, found);
            cache.refreshMatches(matches);
            cache.refreshPendingClaims(claims);

            DashboardSnapshot result = new DashboardSnapshot(
                    lost, found, matches, claims, cache.getDashboardSummary());
            this.snapshot = result;

            if (!Thread.currentThread().isInterrupted() && onLoaded != null) {
                onLoaded.accept(result);
            }
        } catch (Exception e) {
            if (onError != null) {
                onError.accept(e);
            }
        }
    }
}
