package threads;

import models.Notification;

/**
 * Producer Runnable that publishes notifications into the shared NotificationBroker.
 */
public class NotificationProducerTask implements Runnable {

    private final NotificationBroker broker;
    private final Notification notification;

    public NotificationProducerTask(NotificationBroker broker, Notification notification) {
        this.broker = broker;
        this.notification = notification;
    }

    @Override
    public void run() {
        try {
            broker.publish(notification);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
