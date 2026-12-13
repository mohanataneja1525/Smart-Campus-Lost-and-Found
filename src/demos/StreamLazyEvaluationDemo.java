package demos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Lectures 43-46 Demo: Stream API Lazy Evaluation.
 * Demonstrates that intermediate operations (filter, map) do not execute until
 * a terminal operation runs, and short-circuiting (findFirst) stops early.
 */
public class StreamLazyEvaluationDemo {

    public static void main(String[] args) {
        System.out.println("=== Stream API Lazy Evaluation Demo ===");
        List<String> trace = new ArrayList<>();
        Optional<String> match = runLazyPipeline(
                Arrays.asList("Book", "Blue Wallet", "Black Wallet", "Charger"),
                "wallet",
                trace
        );
        for (String step : trace) {
            System.out.println("  " + step);
        }
        System.out.println("First match found: " + match.orElse("None"));
    }

    public static Optional<String> runLazyPipeline(List<String> items,
                                                   String keyword,
                                                   List<String> executionTrace) {
        Stream<String> pipeline = items.stream()
                .filter(name -> {
                    executionTrace.add("filter: " + name);
                    return name.toLowerCase().contains(keyword.toLowerCase());
                })
                .map(name -> {
                    executionTrace.add("map: " + name);
                    return name.toUpperCase();
                });

        // Before terminal operation, zero elements have been processed!
        executionTrace.add("Before terminal op: count=" + executionTrace.size());

        // Terminal short-circuiting operation triggers lazy execution only up to first match
        return pipeline.findFirst();
    }
}
