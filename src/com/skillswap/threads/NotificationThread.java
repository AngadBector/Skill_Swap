package com.skillswap.threads;

import com.skillswap.enums.SessionStatus;
import com.skillswap.model.ExchangeRequest;
import com.skillswap.model.ExchangeSession;
import com.skillswap.service.ExchangeService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Background Daemon Thread monitoring pending exchange requests and scheduled sessions.
 * Demonstrates:
 * - Extending Thread
 * - Daemon thread lifecycle (setDaemon(true))
 * - Thread priorities (setPriority)
 * - sleep() and interrupt() handling
 * - Thread-safe StringBuffer & synchronized alert collection
 */
public class NotificationThread extends Thread {

    private final ExchangeService exchangeService;
    private final long intervalMillis;
    private final List<String> notifications = Collections.synchronizedList(new ArrayList<>());
    private final StringBuffer activityBuffer = new StringBuffer();
    private volatile boolean active = true;

    public NotificationThread(ExchangeService exchangeService, long intervalMillis) {
        super("SkillSwap-NotificationDaemon");
        this.exchangeService = exchangeService;
        this.intervalMillis = Math.max(200, intervalMillis);
        setDaemon(true);
        setPriority(Thread.MIN_PRIORITY);
    }

    @Override
    public void run() {
        activityBuffer.append("Notification daemon started (Priority=").append(getPriority())
                .append(", Daemon=").append(isDaemon()).append(")\n");

        while (active && !isInterrupted()) {
            try {
                scanForAlerts();
                Thread.sleep(intervalMillis);
            } catch (InterruptedException e) {
                activityBuffer.append("Notification daemon interrupted cleanly.\n");
                Thread.currentThread().interrupt();
                break;
            }
        }
        activityBuffer.append("Notification daemon stopped.\n");
    }

    public void scanForAlerts() {
        List<ExchangeRequest> requests = exchangeService.getAllRequests();
        long pendingCount = requests.stream()
                .filter(r -> r.getStatus().name().equals("PENDING"))
                .count();

        List<ExchangeSession> sessions = exchangeService.getAllSessions();
        long scheduledCount = sessions.stream()
                .filter(s -> s.getStatus() == SessionStatus.SCHEDULED || s.getStatus() == SessionStatus.IN_PROGRESS)
                .count();

        String snapshot = String.format("Alert Scan -> Pending Requests: %d | Upcoming/Active Sessions: %d",
                pendingCount, scheduledCount);
        synchronized (notifications) {
            if (notifications.size() >= 25) {
                notifications.remove(0);
            }
            notifications.add(snapshot);
        }
        activityBuffer.append("[").append(getName()).append("] ").append(snapshot).append("\n");
    }

    public void shutdown() {
        active = false;
        interrupt();
    }

    public List<String> getLatestNotifications() {
        synchronized (notifications) {
            return new ArrayList<>(notifications);
        }
    }

    public String getActivitySummary() {
        return activityBuffer.toString();
    }
}

