package threads;

import collections.CampusDataCache;
import dao.ClaimDAO;
import dao.FoundItemDAO;
import dao.LostItemDAO;
import dao.MatchDAO;
import models.MatchResult;
import models.Notification;
import services.MatchingService;

import java.util.List;
import java.util.function.Consumer;

/**
 * Coordinates background threads safely, preventing duplicate matcher threads
 * and supporting clean shutdown with join() and interrupt().
 */
public class ThreadCoordinator {

    private final NotificationBroker notificationBroker = new NotificationBroker(64);
    private NotificationConsumerThread notificationConsumer;
    private BackgroundMatcherThread activeMatcherThread;

    public synchronized void startNotificationWorker(Consumer<Notification> handler, boolean daemon) {
        if (notificationConsumer != null && notificationConsumer.isAlive()) {
            return;
        }
        notificationConsumer = new NotificationConsumerThread(notificationBroker, handler, daemon);
        notificationConsumer.start();
    }

    public void enqueueNotification(Notification notification) {
        Thread producer = new Thread(
                new NotificationProducerTask(notificationBroker, notification),
                "SmartCampus-NotificationProducer");
        producer.start();
    }

    public synchronized boolean triggerBackgroundMatching(MatchingService matchingService,
                                                        Consumer<List<MatchResult>> onSuccess,
                                                        Consumer<Exception> onError) {
        if ((activeMatcherThread != null && activeMatcherThread.isAlive())
                || BackgroundMatcherThread.isMatchingRunning()) {
            return false; // Prevent duplicate background matching thread
        }
        activeMatcherThread = new BackgroundMatcherThread(matchingService, onSuccess, onError);
        activeMatcherThread.start();
        return true;
    }

    public void awaitBackgroundMatching(long timeoutMillis) throws InterruptedException {
        BackgroundMatcherThread thread;
        synchronized (this) {
            thread = activeMatcherThread;
        }
        if (thread != null) {
            thread.join(timeoutMillis);
        }
    }

    public Thread loadDashboardStatsAsync(LostItemDAO lostDAO, FoundItemDAO foundDAO,
                                          MatchDAO matchDAO, ClaimDAO claimDAO,
                                          CampusDataCache cache,
                                          Consumer<DashboardStatsTask.DashboardSnapshot> onLoaded,
                                          Consumer<Exception> onError) {
        Thread loader = new Thread(
                new DashboardStatsTask(lostDAO, foundDAO, matchDAO, claimDAO, cache, onLoaded, onError),
                "SmartCampus-DashboardLoader");
        loader.start();
        return loader;
    }

    public synchronized void shutdown(long joinTimeoutMillis) {
        if (activeMatcherThread != null && activeMatcherThread.isAlive()) {
            activeMatcherThread.requestCancel();
            try {
                activeMatcherThread.join(joinTimeoutMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        notificationBroker.requestShutdown();
        if (notificationConsumer != null && notificationConsumer.isAlive()) {
            try {
                notificationConsumer.join(joinTimeoutMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (notificationConsumer.isAlive()) {
                notificationConsumer.interrupt();
            }
        }
    }

    public NotificationBroker getNotificationBroker() {
        return notificationBroker;
    }

    public NotificationConsumerThread getNotificationConsumer() {
        return notificationConsumer;
    }
}
