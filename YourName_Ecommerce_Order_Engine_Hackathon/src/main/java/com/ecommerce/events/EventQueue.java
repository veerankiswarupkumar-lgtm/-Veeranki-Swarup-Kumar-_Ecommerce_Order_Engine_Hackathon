package com.ecommerce.events;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class EventQueue {
    private final BlockingQueue<Event> queue = new LinkedBlockingQueue<>();

    public void push(String rawEvent) {
        queue.offer(new Event(rawEvent));
    }

    public Event poll(long timeoutMs) throws InterruptedException {
        return queue.poll(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    public int size() { return queue.size(); }
}
