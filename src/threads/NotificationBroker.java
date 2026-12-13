package threads;

import models.Notification;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Thread-safe bounded Producer-Consumer broker using intrinsic locks,
 * synchronized methods, wait(), and notifyAll() (Lectures 26-33).
 */
public class NotificationBroker {

    private final Queue<Notification> queue = new LinkedList<>();
    private final int capacity;
    private volatile boolean shutdownRequested = false;

    public NotificationBroker(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Broker capacity must be positive.");
        }
        this.capacity = capacity;
    }

    /**
     * Producer entry point: waits if buffer is full, enqueues notification, and wakes consumers.
     */
    public synchronized void publish(Notification notification) throws InterruptedException {
        if (notification == null) {
            throw new IllegalArgumentException("Notification cannot be null.");
        }
        while (queue.size() >= capacity && !shutdownRequested) {
            wait();
        }
        if (shutdownRequested) {
            return;
        }
        queue.offer(notification);
        notifyAll();
    }

    /**
     * Consumer entry point: waits while queue is empty until data arrives or shutdown is requested.
     * Returns null when shut down and drained.
     */
    public synchronized Notification take() throws InterruptedException {
        while (queue.isEmpty() && !shutdownRequested) {
            wait();
        }
        if (queue.isEmpty() && shutdownRequested) {
            return null;
        }
        Notification item = queue.poll();
        notifyAll();
        return item;
    }

    /**
     * Signals waiting producers and consumers to wake up and shut down gracefully.
     */
    public synchronized void requestShutdown() {
        this.shutdownRequested = true;
        notifyAll();
    }

    public synchronized boolean isShutdownRequested() {
        return shutdownRequested;
    }

    public synchronized int size() {
        return queue.size();
    }
}
