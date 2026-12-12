package com.skillswap.threads;

import com.skillswap.model.ExchangeRequest;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Shared thread-safe bounded buffer implementing the Producer-Consumer pattern.
 * Demonstrates:
 * - synchronized methods (intrinsic lock on 'this')
 * - synchronized blocks (explicit intrinsic lock object)
 * - wait(), notify(), notifyAll()
 * - StringBuffer for thread-safe mutable log accumulation
 */
public class RequestQueueBuffer {

    private final Queue<ExchangeRequest> buffer = new LinkedList<>();
    private final int capacity;
    private boolean producerFinished = false;

    private final Object counterLock = new Object();
    private int processedCount = 0;
    private int unsynchronizedDemoCounter = 0;
    private int synchronizedDemoCounter = 0;

    // Thread-safe mutable StringBuffer for concurrent log lines
    private final StringBuffer concurrencyLog = new StringBuffer();

    public RequestQueueBuffer(int capacity) {
        this.capacity = Math.max(1, capacity);
    }

    public synchronized void produce(ExchangeRequest request) throws InterruptedException {
        while (buffer.size() >= capacity) {
            appendLog(Thread.currentThread().getName() + " waiting (buffer full)...");
            wait();
        }
        buffer.offer(request);
        appendLog(Thread.currentThread().getName() + " PRODUCED Request #" + request.getId()
                + " (" + request.getSender().getName() + " -> " + request.getReceiver().getName() + ")");
        notifyAll();
    }

    public synchronized ExchangeRequest consume() throws InterruptedException {
        while (buffer.isEmpty()) {
            if (producerFinished) {
                return null;
            }
            appendLog(Thread.currentThread().getName() + " waiting (buffer empty)...");
            wait();
        }
        ExchangeRequest req = buffer.poll();
        notifyAll();
        return req;
    }

    public synchronized void markProducerFinished() {
        this.producerFinished = true;
        notifyAll();
    }

    public void recordProcessed(ExchangeRequest req) {
        // Explicit synchronized block using intrinsic lock object
        synchronized (counterLock) {
            processedCount++;
        }
        appendLog(Thread.currentThread().getName() + " PROCESSED Request #" + req.getId()
                + " [Priority: " + req.getPriorityLevel() + "] | Total processed: " + getProcessedCount());
    }

    public void incrementUnsynchronizedUnsafe() {
        // Intentionally unsynchronized to illustrate race condition behavior during demo
        int current = unsynchronizedDemoCounter;
        Thread.yield();
        unsynchronizedDemoCounter = current + 1;
    }

    public void incrementSynchronizedSafe() {
        synchronized (counterLock) {
            synchronizedDemoCounter++;
        }
    }

    public int getProcessedCount() {
        synchronized (counterLock) {
            return processedCount;
        }
    }

    public int getUnsynchronizedDemoCounter() {
        return unsynchronizedDemoCounter;
    }

    public int getSynchronizedDemoCounter() {
        synchronized (counterLock) {
            return synchronizedDemoCounter;
        }
    }

    public void appendLog(String line) {
        concurrencyLog.append("[").append(Thread.currentThread().getName()).append("] ")
                .append(line).append(System.lineSeparator());
    }

    public String getLogSnapshot() {
        return concurrencyLog.toString();
    }
}

