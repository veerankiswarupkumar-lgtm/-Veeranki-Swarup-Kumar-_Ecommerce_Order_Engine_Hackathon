package com.ecommerce.service;

import com.ecommerce.utils.Constants;
import java.util.Random;

public class PaymentService {
    private final LoggingService logger;
    private final Random random = new Random();
    private boolean forceFailure = false;

    public PaymentService(LoggingService logger) {
        this.logger = logger;
    }

    public boolean processPayment(String orderId, double amount) {
        if (forceFailure) {
            logger.log("PAYMENT FORCED FAILURE: Order=" + orderId + " amount=₹" + amount);
            System.out.println("  ✗ Payment FAILED (failure mode active) for Order: " + orderId);
            return false;
        }

        boolean success = random.nextDouble() > Constants.PAYMENT_FAILURE_RATE;
        if (success) {
            logger.log("PAYMENT SUCCESS: Order=" + orderId + " amount=₹" + amount);
            System.out.println("  ✓ Payment SUCCESS for Order: " + orderId + " | Amount: ₹" + String.format("%.2f", amount));
        } else {
            logger.log("PAYMENT FAILED: Order=" + orderId + " amount=₹" + amount);
            System.out.println("  ✗ Payment FAILED for Order: " + orderId + " (random failure simulation)");
        }
        return success;
    }

    public void setForceFailure(boolean forceFailure) {
        this.forceFailure = forceFailure;
        logger.log("Payment failure mode set to: " + forceFailure);
    }

    public boolean isForceFailure() { return forceFailure; }
}
