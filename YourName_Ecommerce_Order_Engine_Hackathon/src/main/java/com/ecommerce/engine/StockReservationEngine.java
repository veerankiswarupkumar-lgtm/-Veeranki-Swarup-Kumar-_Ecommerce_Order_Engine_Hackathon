package com.ecommerce.engine;

import com.ecommerce.exception.CustomException;
import com.ecommerce.service.InventoryService;
import com.ecommerce.service.LoggingService;

public class StockReservationEngine {
    private final InventoryService inventoryService;
    private final LoggingService logger;

    public StockReservationEngine(InventoryService inventoryService, LoggingService logger) {
        this.inventoryService = inventoryService;
        this.logger = logger;
    }

    public void reserve(String productId, int qty, String userId) {
        boolean ok = inventoryService.reserveStock(productId, qty, userId);
        if (!ok) throw new CustomException("RESERVE_FAILED",
                "Could not reserve " + qty + " units of " + productId + " for " + userId);
        System.out.println("  ✓ Reserved " + qty + " unit(s) of " + productId + " for " + userId);
    }

    public void release(String productId, int qty, String userId) {
        inventoryService.releaseReservation(productId, qty, userId);
        System.out.println("  ✓ Released " + qty + " unit(s) of " + productId + " for " + userId);
    }

    public void simulateConcurrentReservation(String productId, int qtyPerUser, String[] users) {
        System.out.println("\n  Simulating concurrent reservation for product: " + productId);
        System.out.println("  Available stock: " + inventoryService.getAvailableStock(productId));

        Thread[] threads = new Thread[users.length];
        int[] results = new int[users.length];

        for (int i = 0; i < users.length; i++) {
            final int idx = i;
            final String user = users[i];
            threads[i] = new Thread(() -> {
                try {
                    boolean ok = inventoryService.reserveStock(productId, qtyPerUser, user);
                    results[idx] = ok ? 1 : 0;
                    System.out.println("  [" + user + "] reserve attempt → " + (ok ? "✓ SUCCESS" : "✗ FAILED"));
                    logger.log("CONCURRENT: " + user + " tried to reserve " + qtyPerUser + " of " + productId + " → " + (ok ? "SUCCESS" : "FAILED"));
                } catch (Exception e) {
                    results[idx] = 0;
                    System.out.println("  [" + user + "] → ✗ ERROR: " + e.getMessage());
                }
            });
        }

        for (Thread t : threads) t.start();
        for (Thread t : threads) {
            try { t.join(); } catch (InterruptedException ignored) {}
        }

        int successes = 0;
        for (int r : results) successes += r;
        System.out.println("\n  Result: " + successes + "/" + users.length + " reservations succeeded.");
        System.out.println("  Remaining available stock: " + inventoryService.getAvailableStock(productId));
    }
}
