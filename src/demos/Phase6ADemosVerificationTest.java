package demos;

import exceptions.InvalidItemException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Phase 6A Verification Runner:
 * Executes and validates all standalone Lectures 1-54 gap demonstration classes in src/demos/.
 */
public class Phase6ADemosVerificationTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("====================================================");
        System.out.println("  PHASE 6A VERIFICATION: STANDALONE SYLLABUS DEMOS");
        System.out.println("====================================================");

        try {
            // 1. StringPoolAndImmutabilityDemo (Lectures 6-9)
            StringPoolAndImmutabilityDemo.main(new String[0]);
            assertCheck(StringPoolAndImmutabilityDemo.verifyDemoAssertions(),
                    "StringPoolAndImmutabilityDemo verified String immutability, pool ==, and intern()");

            // 2. ExceptionPropagationDemo (Lectures 10-15)
            ExceptionPropagationDemo.main(new String[0]);
            boolean checkedPropagated = false;
            try {
                ExceptionPropagationDemo.layerOneChecked("  ");
            } catch (InvalidItemException e) {
                checkedPropagated = true;
            }
            boolean uncheckedPropagated = false;
            try {
                ExceptionPropagationDemo.layerOneUnchecked(0);
            } catch (IllegalArgumentException e) {
                uncheckedPropagated = true;
            }
            assertCheck(checkedPropagated && uncheckedPropagated,
                    "ExceptionPropagationDemo verified multi-layer checked & unchecked propagation");

            // 3. ListIteratorDemo (Lectures 16-25)
            ListIteratorDemo.main(new String[0]);
            List<String> updated = ListIteratorDemo.runBidirectionalUpdate();
            assertCheck(updated.contains("Electronics") && updated.contains("Keys") && !updated.contains("Earbuds"),
                    "ListIteratorDemo verified bidirectional traversal, set(), and add()");

            // 4. ThreadLifecycleAndRaceDemo (Lectures 26-33)
            ThreadLifecycleAndRaceDemo.main(new String[0]);
            int syncCount = ThreadLifecycleAndRaceDemo.runSynchronizedCounterTest(4, 2500);
            assertCheck(syncCount == 10000,
                    "ThreadLifecycleAndRaceDemo verified synchronized counter exactness (" + syncCount + "/10000)");

            // 5. Stream API Lazy Evaluation Demo (Lectures 43-46)
            StreamLazyEvaluationDemo.main(new String[0]);
            List<String> trace = new ArrayList<>();
            Optional<String> lazyMatch = StreamLazyEvaluationDemo.runLazyPipeline(
                    Arrays.asList("Book", "Blue Wallet", "Black Wallet", "Charger"),
                    "wallet",
                    trace
            );
            assertCheck("Before terminal op: count=0".equals(trace.get(0))
                            && lazyMatch.isPresent()
                            && "BLUE WALLET".equals(lazyMatch.get())
                            && !trace.contains("filter: Black Wallet"),
                    "StreamLazyEvaluationDemo proved lazy execution and findFirst() short-circuiting");

        } catch (Exception e) {
            failed++;
            System.out.println("  [FAIL] Unexpected error in Phase 6A verification: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("\n====================================================");
        System.out.println("  PHASE 6A SUMMARY: PASSED=" + passed + ", FAILED=" + failed);
        System.out.println("====================================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void assertCheck(boolean condition, String description) {
        if (condition) {
            passed++;
            System.out.println("  [PASS] " + description);
        } else {
            failed++;
            System.out.println("  [FAIL] " + description);
        }
    }
}
