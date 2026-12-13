package generics;

import models.CampusItem;
import models.LostItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Generic methods and bounded wildcard utilities (Lectures 47-48).
 */
public final class GenericCollectionUtils {

    private GenericCollectionUtils() {
    }

    /** Generic method returning a filtered copy of any list. */
    public static <T> List<T> filterList(List<T> source, Predicate<T> predicate) {
        List<T> result = new ArrayList<>();
        if (source == null || predicate == null) {
            return result;
        }
        for (T element : source) {
            if (predicate.test(element)) {
                result.add(element);
            }
        }
        return result;
    }

    /** Upper-bounded wildcard (? extends CampusItem) for reading any item list uniformly. */
    public static List<String> extractSummaries(List<? extends CampusItem> items) {
        List<String> summaries = new ArrayList<>();
        if (items == null) {
            return summaries;
        }
        for (CampusItem item : items) {
            summaries.add(item.generateSummary());
        }
        return summaries;
    }

    /** Lower-bounded wildcard (? super LostItem) for safely copying LostItems into a broader list. */
    public static void copyLostItems(List<? super LostItem> destination, List<LostItem> source) {
        if (destination == null || source == null) {
            return;
        }
        destination.addAll(source);
    }
}
