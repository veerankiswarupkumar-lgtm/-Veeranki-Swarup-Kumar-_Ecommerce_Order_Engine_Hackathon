package com.ecommerce.service;

import com.ecommerce.concurrency.LockManager;
import com.ecommerce.exception.CustomException;
import com.ecommerce.model.Product;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.utils.Constants;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InventoryService {
    private final ProductRepository productRepo;
    private final LockManager lockManager;
    private final LoggingService logger;

    // Track reservation timestamps: productId -> Map<reservationId, timestamp>
    private final ConcurrentHashMap<String, Long> reservationTimestamps = new ConcurrentHashMap<>();

    public InventoryService(ProductRepository productRepo, LockManager lockManager, LoggingService logger) {
        this.productRepo = productRepo;
        this.lockManager = lockManager;
        this.logger = logger;
    }

    public boolean reserveStock(String productId, int qty, String userId) {
        lockManager.lock(productId);
        try {
            Product p = productRepo.findById(productId)
                    .orElseThrow(() -> new CustomException("NOT_FOUND", "Product not found: " + productId));
            if (p.getAvailableStock() < qty) {
                logger.log("RESERVE FAILED: " + productId + " qty=" + qty + " available=" + p.getAvailableStock());
                return false;
            }
            boolean ok = p.reserveStock(qty);
            if (ok) {
                String key = productId + ":" + userId;
                reservationTimestamps.put(key, System.currentTimeMillis());
                logger.log(userId + " reserved " + productId + " qty=" + qty);
            }
            return ok;
        } finally {
            lockManager.unlock(productId);
        }
    }

    public void releaseReservation(String productId, int qty, String userId) {
        lockManager.lock(productId);
        try {
            productRepo.findById(productId).ifPresent(p -> {
                p.releaseReservation(qty);
                reservationTimestamps.remove(productId + ":" + userId);
                logger.log(userId + " released reservation " + productId + " qty=" + qty);
            });
        } finally {
            lockManager.unlock(productId);
        }
    }

    public boolean deductStock(String productId, int qty) {
        lockManager.lock(productId);
        try {
            Product p = productRepo.findById(productId)
                    .orElseThrow(() -> new CustomException("NOT_FOUND", "Product not found: " + productId));
            boolean ok = p.deductStock(qty);
            if (ok) logger.log("Stock deducted: " + productId + " qty=" + qty + " remaining=" + p.getStock());
            return ok;
        } finally {
            lockManager.unlock(productId);
        }
    }

    public void restoreStock(String productId, int qty) {
        lockManager.lock(productId);
        try {
            productRepo.findById(productId).ifPresent(p -> {
                p.restoreStock(qty);
                logger.log("Stock restored: " + productId + " qty=" + qty + " new total=" + p.getStock());
            });
        } finally {
            lockManager.unlock(productId);
        }
    }

    public int getAvailableStock(String productId) {
        return productRepo.findById(productId).map(Product::getAvailableStock).orElse(0);
    }

    public void checkAndExpireReservations() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Long> entry : reservationTimestamps.entrySet()) {
            if (now - entry.getValue() > Constants.RESERVATION_EXPIRY_MS) {
                String[] parts = entry.getKey().split(":");
                String productId = parts[0];
                String userId = parts.length > 1 ? parts[1] : "UNKNOWN";
                productRepo.findById(productId).ifPresent(p -> {
                    p.releaseReservation(1); // release 1 unit as approximation; improve with qty tracking if needed
                    logger.log("EXPIRY: Reservation expired for " + productId + " user=" + userId);
                });
                reservationTimestamps.remove(entry.getKey());
            }
        }
    }

    public Collection<Product> getLowStockProducts() {
        return productRepo.findAll().stream()
                .filter(p -> p.getAvailableStock() <= Constants.LOW_STOCK_THRESHOLD && p.getAvailableStock() > 0)
                .toList();
    }

    public Collection<Product> getOutOfStockProducts() {
        return productRepo.findAll().stream()
                .filter(p -> p.getAvailableStock() == 0)
                .toList();
    }

    public ProductRepository getProductRepo() { return productRepo; }
}
