package threads;

import models.MatchResult;
import services.MatchingService;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Background worker extending Thread (Lectures 26-33) to run the Smart Matching
 * algorithm off the caller/UI thread while preventing duplicate concurrent runs.
 */
public class BackgroundMatcherThread extends Thread {

    private static final Object MATCH_LOCK = new Object();
    private static volatile boolean matchingRunning = false;

    private final MatchingService matchingService;
    private final Consumer<List<MatchResult>> onSuccess;
    private final Consumer<Exception> onError;
    private volatile boolean cancelled = false;
    private List<MatchResult> results = Collections.emptyList();

    public BackgroundMatcherThread(MatchingService matchingService,
                                   Consumer<List<MatchResult>> onSuccess,
                                   Consumer<Exception> onError) {
        super("SmartCampus-MatcherThread");
        this.matchingService = matchingService;
        this.onSuccess = onSuccess;
        this.onError = onError;
        setPriority(Thread.NORM_PRIORITY);
    }

    public static boolean isMatchingRunning() {
        return matchingRunning;
    }

    public void requestCancel() {
        this.cancelled = true;
        this.interrupt();
    }

    public List<MatchResult> getResults() {
        return results;
    }

    @Override
    public void run() {
        synchronized (MATCH_LOCK) {
            if (matchingRunning) {
                if (onError != null) {
                    onError.accept(new IllegalStateException(
                            "Background matching is already running; duplicate run skipped."));
                }
                return;
            }
            matchingRunning = true;
        }

        try {
            if (cancelled || Thread.currentThread().isInterrupted()) {
                return;
            }
            List<MatchResult> computed = matchingService.runFullMatching();
            if (!cancelled && !Thread.currentThread().isInterrupted()) {
                this.results = computed;
                if (onSuccess != null) {
                    onSuccess.accept(computed);
                }
            }
        } catch (Exception e) {
            if (!cancelled && onError != null) {
                onError.accept(e);
            }
        } finally {
            synchronized (MATCH_LOCK) {
                matchingRunning = false;
            }
        }
    }
}
