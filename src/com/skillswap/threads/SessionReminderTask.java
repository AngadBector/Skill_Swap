package com.skillswap.threads;

import com.skillswap.enums.SessionStatus;
import com.skillswap.model.ExchangeSession;
import com.skillswap.service.ExchangeService;

import java.util.List;

/**
 * Runnable task simulating a session reminder check across active exchange sessions.
 * Demonstrates Runnable interface, Thread priorities, sleep(), and StringBuffer logging.
 */
public class SessionReminderTask implements Runnable {

    private final ExchangeService exchangeService;
    private final StringBuffer reminderReport;

    public SessionReminderTask(ExchangeService exchangeService, StringBuffer reminderReport) {
        this.exchangeService = exchangeService;
        this.reminderReport = reminderReport;
    }

    @Override
    public void run() {
        List<ExchangeSession> sessions = exchangeService.getAllSessions();
        reminderReport.append("[").append(Thread.currentThread().getName())
                .append(" | Priority=").append(Thread.currentThread().getPriority())
                .append("] Checking ").append(sessions.size()).append(" session(s)...\n");

        int upcoming = 0;
        for (ExchangeSession s : sessions) {
            if (s.getStatus() == SessionStatus.SCHEDULED || s.getStatus() == SessionStatus.IN_PROGRESS) {
                upcoming++;
                reminderReport.append("  -> Reminder: Session #").append(s.getId())
                        .append(" (").append(s.getTopic()).append(") at ")
                        .append(s.getScheduledTime()).append(" [")
                        .append(s.getMentor().getName()).append(" & ")
                        .append(s.getLearner().getName()).append("]\n");
            }
            try {
                Thread.sleep(25);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                reminderReport.append("  -> Session reminder task interrupted.\n");
                return;
            }
        }
        if (upcoming == 0) {
            reminderReport.append("  -> No upcoming sessions scheduled right now.\n");
        }
    }
}

