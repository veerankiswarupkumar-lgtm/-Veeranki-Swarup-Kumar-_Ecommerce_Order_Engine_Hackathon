package com.ecommerce.scheduler;

import com.ecommerce.service.InventoryService;
import com.ecommerce.service.LoggingService;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ReservationExpiryService {
    private final InventoryService inventoryService;
    private final LoggingService logger;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "ReservationExpiry");
        t.setDaemon(true);
        return t;
    });

    public ReservationExpiryService(InventoryService inventoryService, LoggingService logger) {
        this.inventoryService = inventoryService;
        this.logger = logger;
    }

    public void start() {
        // Check every 60 seconds for expired reservations
        scheduler.scheduleAtFixedRate(() -> {
            try {
                inventoryService.checkAndExpireReservations();
            } catch (Exception e) {
                logger.log("EXPIRY SCHEDULER ERROR: " + e.getMessage());
            }
        }, 60, 60, TimeUnit.SECONDS);
        logger.log("Reservation expiry scheduler started (interval: 60s)");
    }

    public void stop() {
        scheduler.shutdownNow();
    }
}
