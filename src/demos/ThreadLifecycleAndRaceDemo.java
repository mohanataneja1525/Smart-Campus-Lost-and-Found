package demos;

/**
 * Lectures 26-33 Demo:
 *  1. start() vs run() (calling run() directly runs on the main thread)
 *  2. Thread Lifecycle States (NEW -> RUNNABLE -> TIMED_WAITING -> TERMINATED)
 *  3. Race Condition on unsynchronized counter vs atomic preservation with synchronized
 *  4. sleep() and notify() demonstration
 */
public class ThreadLifecycleAndRaceDemo {

    private static int unsafeCounter = 0;
    private static int safeCounter = 0;

    private static synchronized void incrementSafe() {
        safeCounter++;
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== Thread Lifecycle, start() vs run() & Race Condition Demo ===");

        // 1. start() vs run()
        String[] capturedThreadNames = new String[2];
        Thread sample = new Thread(() -> capturedThreadNames[0] = Thread.currentThread().getName(),
                "WorkerThread-A");
        sample.run(); // Executes synchronously on 'main' thread!
        capturedThreadNames[1] = capturedThreadNames[0];
        System.out.println("Direct run() executed on thread : " + capturedThreadNames[1]);

        Thread started = new Thread(() -> {
            try {
                Thread.sleep(60);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            capturedThreadNames[0] = Thread.currentThread().getName();
        }, "WorkerThread-B");

        System.out.println("State before start()            : " + started.getState()); // NEW
        started.start();
        System.out.println("State right after start()       : " + started.getState()); // RUNNABLE
        Thread.sleep(20);
        System.out.println("State during sleep()            : " + started.getState()); // TIMED_WAITING or TERMINATED
        started.join();
        System.out.println("State after join()              : " + started.getState()); // TERMINATED
        System.out.println("start() executed on thread      : " + capturedThreadNames[0]);

        // 2. Race condition vs synchronized counter
        int safeResult = runSynchronizedCounterTest(2, 5000);
        System.out.println("Unsynchronized counter (may lose updates): " + unsafeCounter + " / 10000");
        System.out.println("Synchronized counter (always exact)      : " + safeResult + " / 10000");
    }

    public static int runSynchronizedCounterTest(int threads, int incrementsPerThread) throws InterruptedException {
        unsafeCounter = 0;
        safeCounter = 0;
        Thread[] workers = new Thread[threads];
        for (int i = 0; i < threads; i++) {
            workers[i] = new Thread(() -> {
                for (int k = 0; k < incrementsPerThread; k++) {
                    unsafeCounter++; // intentional race condition for comparison
                    incrementSafe(); // protected by intrinsic lock
                }
            });
            workers[i].start();
        }
        for (Thread w : workers) {
            w.join();
        }
        return safeCounter;
    }
}
