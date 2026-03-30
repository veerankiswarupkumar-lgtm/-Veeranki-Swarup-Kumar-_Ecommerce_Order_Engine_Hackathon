package com.ecommerce;

import com.ecommerce.cli.MenuHandler;
import com.ecommerce.scheduler.ReservationExpiryService;
import com.ecommerce.service.*;
import com.ecommerce.engine.*;
import com.ecommerce.repository.*;
import com.ecommerce.concurrency.LockManager;
import com.ecommerce.events.EventQueue;
import com.ecommerce.events.EventProcessor;

public class MainApplication {
    public static void main(String[] args) {
        // Repositories
        ProductRepository productRepo = new ProductRepository();
        CartRepository cartRepo = new CartRepository();
        OrderRepository orderRepo = new OrderRepository();
        UserRepository userRepo = new UserRepository();

        // Core utilities
        LockManager lockManager = new LockManager();
        EventQueue eventQueue = new EventQueue();

        // Services
        LoggingService loggingService = new LoggingService();
        InventoryService inventoryService = new InventoryService(productRepo, lockManager, loggingService);
        ProductService productService = new ProductService(productRepo, loggingService);
        CartService cartService = new CartService(cartRepo, productRepo, inventoryService, loggingService);
        CouponService couponService = new CouponService();
        PaymentService paymentService = new PaymentService(loggingService);
        FraudService fraudService = new FraudService(orderRepo);

        // Engines
        StateMachineEngine stateMachine = new StateMachineEngine();
        TransactionManager txManager = new TransactionManager(loggingService);
        StockReservationEngine stockEngine = new StockReservationEngine(inventoryService, loggingService);
        OrderPlacementEngine orderEngine = new OrderPlacementEngine(
                cartRepo, orderRepo, inventoryService, paymentService,
                couponService, stateMachine, txManager, eventQueue,
                loggingService, fraudService);
        FailureHandler failureHandler = new FailureHandler(loggingService);

        // Event processor
        EventProcessor eventProcessor = new EventProcessor(eventQueue, loggingService);
        eventProcessor.startProcessing();

        // Reservation expiry scheduler
        ReservationExpiryService expiryService = new ReservationExpiryService(inventoryService, loggingService);
        expiryService.start();

        OrderService orderService = new OrderService(orderRepo, inventoryService, stateMachine, loggingService);

        // CLI
        MenuHandler menuHandler = new MenuHandler(
                productService, cartService, orderEngine, orderService,
                inventoryService, couponService, loggingService,
                stockEngine, failureHandler, userRepo);
        menuHandler.start();

        // Shutdown
        eventProcessor.stopProcessing();
        expiryService.stop();
        System.out.println("System shutdown. Goodbye!");
    }
}
