package com.ecommerce.engine;

import com.ecommerce.service.LoggingService;

import java.util.Random;

public class FailureHandler {
    private final LoggingService logger;
    private final Random random = new Random();
    private boolean failureMode = false;

    public FailureHandler(LoggingService logger) {
        this.logger = logger;
    }

    public boolean shouldFail(String operation) {
        if (!failureMode) return false;
        boolean fail = random.nextBoolean();
        if (fail) {
            logger.log("FAILURE INJECTED: " + operation);
            System.out.println("  ⚡ Failure injected in: " + operation);
        }
        return fail;
    }

    public void setFailureMode(boolean on) {
        this.failureMode = on;
        logger.log("Failure injection mode: " + (on ? "ON" : "OFF"));
        System.out.println("  ⚡ Failure injection mode: " + (on ? "ON ⚠" : "OFF ✓"));
    }

    public boolean isFailureModeOn() { return failureMode; }
}
