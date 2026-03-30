package com.ecommerce.events;

import com.ecommerce.service.LoggingService;

import java.util.concurrent.atomic.AtomicBoolean;

public class EventProcessor {
    private final EventQueue eventQueue;
    private final LoggingService logger;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread processorThread;

    public EventProcessor(EventQueue eventQueue, LoggingService logger) {
        this.eventQueue = eventQueue;
        this.logger = logger;
    }

    public void startProcessing() {
        running.set(true);
        processorThread = new Thread(() -> {
            while (running.get()) {
                try {
                    Event event = eventQueue.poll(500);
                    if (event != null) {
                        processEvent(event);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    logger.log("EVENT PROCESSOR ERROR: " + e.getMessage() + " — stopping further events");
                    // Failure stops next events
                    break;
                }
            }
        }, "EventProcessor");
        processorThread.setDaemon(true);
        processorThread.start();
    }

    private void processEvent(Event event) {
        logger.log("EVENT PROCESSED: " + event.getType() + " | " + event.getPayload());
        switch (event.getType()) {
            case "ORDER_CREATED"     -> logger.log("→ Notification: Order created - " + event.getPayload());
            case "PAYMENT_SUCCESS"   -> logger.log("→ Notification: Payment confirmed - " + event.getPayload());
            case "PAYMENT_FAILED"    -> logger.log("→ Notification: Payment failed - " + event.getPayload());
            case "INVENTORY_UPDATED" -> logger.log("→ Inventory sync triggered - " + event.getPayload());
            default                  -> logger.log("→ Unknown event type: " + event.getType());
        }
    }

    public void stopProcessing() {
        running.set(false);
        if (processorThread != null) processorThread.interrupt();
    }
}
