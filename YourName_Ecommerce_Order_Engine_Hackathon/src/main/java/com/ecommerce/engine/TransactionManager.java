package com.ecommerce.engine;

import com.ecommerce.service.LoggingService;

import java.util.ArrayDeque;
import java.util.Deque;

public class TransactionManager {
    private final LoggingService logger;

    public TransactionManager(LoggingService logger) {
        this.logger = logger;
    }

    public Transaction begin(String transactionName) {
        logger.log("TX BEGIN: " + transactionName);
        return new Transaction(transactionName, logger);
    }

    public static class Transaction {
        private final String name;
        private final LoggingService logger;
        private final Deque<Runnable> rollbackActions = new ArrayDeque<>();
        private boolean committed = false;
        private boolean rolledBack = false;

        public Transaction(String name, LoggingService logger) {
            this.name = name;
            this.logger = logger;
        }

        public void addRollback(Runnable action) {
            rollbackActions.push(action); // push so rollback is LIFO
        }

        public void commit() {
            committed = true;
            logger.log("TX COMMIT: " + name);
        }

        public void rollback() {
            if (rolledBack) return;
            rolledBack = true;
            logger.log("TX ROLLBACK: " + name + " - undoing " + rollbackActions.size() + " step(s)");
            System.out.println("  ↩ Rolling back transaction: " + name);
            while (!rollbackActions.isEmpty()) {
                try {
                    rollbackActions.pop().run();
                } catch (Exception e) {
                    logger.log("TX ROLLBACK ERROR: " + e.getMessage());
                }
            }
        }

        public boolean isCommitted() { return committed; }
    }
}
