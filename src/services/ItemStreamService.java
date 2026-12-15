package services;

import models.CampusItem;
import models.MatchResult;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Provides Stream API pipelines, Lambda expressions, Functional Interfaces,
 * and Method References for filtering, searching, sorting, and paginating items (Lectures 43-46).
 */
public class ItemStreamService {

    /** Custom Functional Interface for flexible item filtering predicates. */
    @FunctionalInterface
    public interface ItemFilterRule<T extends CampusItem> {
        boolean test(T item);
    }

    public <T extends CampusItem> List<T> filterWithRule(List<T> items, ItemFilterRule<T> rule) {
        if (items == null) {
            return Collections.emptyList();
        }
        if (rule == null) {
            return items.stream().filter(Objects::nonNull).collect(Collectors.toList());
        }
        return items.stream()
                .filter(Objects::nonNull)
                .filter(rule::test)
                .collect(Collectors.toList());
    }

    public <T extends CampusItem> List<T> filterByCategory(List<T> items, String category) {
        if (items == null) {
            return Collections.emptyList();
        }
        if (category == null || category.trim().isEmpty() || "ALL".equalsIgnoreCase(category.trim())) {
            return items.stream().filter(Objects::nonNull).collect(Collectors.toList());
        }
        String target = category.trim();
        return items.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getCategory() != null && item.getCategory().equalsIgnoreCase(target))
                .collect(Collectors.toList());
    }

    public <T extends CampusItem> List<T> searchByLocation(List<T> items, String locationKeyword) {
        if (items == null) {
            return Collections.emptyList();
        }
        if (locationKeyword == null || locationKeyword.trim().isEmpty()) {
            return items.stream().filter(Objects::nonNull).collect(Collectors.toList());
        }
        String needle = locationKeyword.trim().toLowerCase();
        return items.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getLocation() != null
                        && item.getLocation().toLowerCase().contains(needle))
                .collect(Collectors.toList());
    }

    public <T extends CampusItem> List<T> sortByDateNewestFirst(List<T> items) {
        if (items == null) {
            return Collections.emptyList();
        }
        return items.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(CampusItem::getEventDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    public List<String> getDistinctCategories(List<? extends CampusItem> items) {
        if (items == null) {
            return Collections.emptyList();
        }
        return items.stream()
                .filter(Objects::nonNull)
                .map(CampusItem::getCategory)
                .filter(c -> c != null && !c.trim().isEmpty())
                .map(String::trim)
                .distinct()
                .sorted(String::compareToIgnoreCase)
                .collect(Collectors.toList());
    }

    /** Demonstrates skip() + limit() for paginated search results. */
    public <T extends CampusItem> List<T> getPaginatedItems(List<T> items, int pageNumber, int pageSize) {
        if (items == null) {
            return Collections.emptyList();
        }
        int safePage = Math.max(1, pageNumber);
        int safeSize = Math.max(1, pageSize);
        long toSkip = (long) (safePage - 1) * safeSize;
        return items.stream()
                .skip(toSkip)
                .limit(safeSize)
                .collect(Collectors.toList());
    }

    public List<MatchResult> getHighConfidenceMatches(List<MatchResult> matches, double minScore) {
        if (matches == null) {
            return Collections.emptyList();
        }
        return matches.stream()
                .filter(Objects::nonNull)
                .filter(m -> m.getMatchScore() != null && m.getMatchScore() >= minScore)
                .sorted()
                .collect(Collectors.toList());
    }

    public Map<String, Long> countByCategory(List<? extends CampusItem> items) {
        if (items == null) {
            return Collections.emptyMap();
        }
        return items.stream()
                .filter(item -> item != null && item.getCategory() != null)
                .collect(Collectors.groupingBy(CampusItem::getCategory, Collectors.counting()));
    }
}
