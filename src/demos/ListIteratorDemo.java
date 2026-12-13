package demos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ListIterator;

/**
 * Lectures 16-25 Demo: Bidirectional traversal and safe in-place modification
 * using ListIterator (forward, backward, set, and add).
 */
public class ListIteratorDemo {

    public static void main(String[] args) {
        System.out.println("=== ListIterator Bidirectional Traversal Demo ===");
        List<String> categories = new ArrayList<>(Arrays.asList("Wallet", "ID Card", "Earbuds", "Other"));

        ListIterator<String> it = categories.listIterator();

        System.out.println("-- Forward pass (updating 'Earbuds' -> 'Electronics') --");
        while (it.hasNext()) {
            String current = it.next();
            if ("Earbuds".equals(current)) {
                it.set("Electronics"); // safe in-place replacement during iteration
            }
            System.out.println("  Forward index=" + it.previousIndex() + " -> " + categories.get(it.previousIndex()));
        }

        System.out.println("-- Backward pass (inserting 'Keys' before 'Other') --");
        List<String> reverseOrder = new ArrayList<>();
        while (it.hasPrevious()) {
            String prev = it.previous();
            reverseOrder.add(prev);
            if ("Other".equals(prev)) {
                it.add("Keys"); // inserts before current element
                it.previous();  // step over inserted item during reverse scan
            }
        }
        System.out.println("Visited in reverse : " + reverseOrder);
        System.out.println("Final updated list : " + categories);
    }

    public static List<String> runBidirectionalUpdate() {
        List<String> categories = new ArrayList<>(Arrays.asList("Wallet", "ID Card", "Earbuds", "Other"));
        ListIterator<String> it = categories.listIterator();
        while (it.hasNext()) {
            if ("Earbuds".equals(it.next())) {
                it.set("Electronics");
            }
        }
        while (it.hasPrevious()) {
            if ("Other".equals(it.previous())) {
                it.add("Keys");
                break;
            }
        }
        return categories;
    }
}
