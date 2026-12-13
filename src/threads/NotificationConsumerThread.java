package threads;

import models.Notification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Consumer Thread processing queued notifications from NotificationBroker
 * until gracefully shut down or interrupted.
 */
public class NotificationConsumerThread extends Thread {

    private final NotificationBroker broker;
    private final Consumer<Notification> handler;
    private final List<Notification> processedNotifications = Collections.synchronizedList(new ArrayList<>());

    public NotificationConsumerThread(NotificationBroker broker,
                                      Consumer<Notification> handler,
                                      boolean daemon) {
        super("SmartCampus-NotificationConsumer");
        this.broker = broker;
        this.handler = handler;
        setDaemon(daemon);
    }

    public List<Notification> getProcessedNotifications() {
        synchronized (processedNotifications) {
            return new ArrayList<>(processedNotifications);
        }
    }

    public int getProcessedCount() {
        return processedNotifications.size();
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Notification next = broker.take();
                if (next == null) {
                    break; // Broker shut down and drained
                }
                if (handler != null) {
                    handler.accept(next);
                }
                processedNotifications.add(next);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
