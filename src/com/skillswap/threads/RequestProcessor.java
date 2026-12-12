package com.skillswap.threads;

import com.skillswap.model.ExchangeRequest;

/**
 * Consumer Runnable processing queued ExchangeRequests concurrently.
 * Demonstrates:
 * - Implementing Runnable
 * - Producer-Consumer consumption
 * - Thread.sleep() and interrupt()
 */
public class RequestProcessor implements Runnable {

    private final RequestQueueBuffer buffer;
    private final long processingDelayMs;

    public RequestProcessor(RequestQueueBuffer buffer, long processingDelayMs) {
        this.buffer = buffer;
        this.processingDelayMs = Math.max(10, processingDelayMs);
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                ExchangeRequest req = buffer.consume();
                if (req == null) {
                    break; // Producer finished and buffer drained
                }
                Thread.sleep(processingDelayMs);
                buffer.recordProcessed(req);
            }
        } catch (InterruptedException e) {
            buffer.appendLog("Consumer interrupted while waiting/processing.");
            Thread.currentThread().interrupt();
        }
    }
}

