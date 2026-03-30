package com.ecommerce.service;

import com.ecommerce.exception.CustomException;
import com.ecommerce.model.Cart;
import com.ecommerce.model.CartItem;
import com.ecommerce.model.Product;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.ProductRepository;

public class CartService {
    private final CartRepository cartRepo;
    private final ProductRepository productRepo;
    private final InventoryService inventoryService;
    private final LoggingService logger;

    public CartService(CartRepository cartRepo, ProductRepository productRepo,
                       InventoryService inventoryService, LoggingService logger) {
        this.cartRepo = cartRepo;
        this.productRepo = productRepo;
        this.inventoryService = inventoryService;
        this.logger = logger;
    }

    public void addToCart(String userId, String productId, int qty) {
        if (qty <= 0) throw new CustomException("INVALID_QTY", "Quantity must be > 0.");
        Product p = productRepo.findById(productId)
                .orElseThrow(() -> new CustomException("NOT_FOUND", "Product not found: " + productId));

        if (p.getAvailableStock() < qty)
            throw new CustomException("OUT_OF_STOCK",
                    "Not enough stock. Available: " + p.getAvailableStock());

        // Reserve stock
        boolean reserved = inventoryService.reserveStock(productId, qty, userId);
        if (!reserved)
            throw new CustomException("RESERVE_FAILED", "Could not reserve stock for " + productId);

        Cart cart = cartRepo.getOrCreate(userId);
        cart.addItem(new CartItem(productId, p.getName(), p.getPrice(), qty));
        logger.log(userId + " added " + productId + " qty=" + qty + " to cart");
    }

    public void removeFromCart(String userId, String productId) {
        Cart cart = cartRepo.getOrCreate(userId);
        CartItem item = cart.getItems().get(productId);
        if (item == null) throw new CustomException("NOT_IN_CART", "Item not in cart: " + productId);

        // Release reservation
        inventoryService.releaseReservation(productId, item.getQuantity(), userId);
        cart.removeItem(productId);
        logger.log(userId + " removed " + productId + " from cart");
    }

    public void updateQuantity(String userId, String productId, int newQty) {
        Cart cart = cartRepo.getOrCreate(userId);
        CartItem item = cart.getItems().get(productId);
        if (item == null) throw new CustomException("NOT_IN_CART", "Item not in cart: " + productId);

        int diff = newQty - item.getQuantity();
        if (diff > 0) {
            boolean reserved = inventoryService.reserveStock(productId, diff, userId);
            if (!reserved) throw new CustomException("OUT_OF_STOCK", "Cannot increase qty, insufficient stock.");
        } else if (diff < 0) {
            inventoryService.releaseReservation(productId, -diff, userId);
        }

        if (newQty <= 0) {
            cart.removeItem(productId);
        } else {
            cart.updateQuantity(productId, newQty);
        }
        logger.log(userId + " updated cart item " + productId + " qty=" + newQty);
    }

    public Cart getCart(String userId) {
        return cartRepo.getOrCreate(userId);
    }

    public void printCart(String userId) {
        Cart cart = cartRepo.getOrCreate(userId);
        System.out.println("  Cart for user: " + userId);
        System.out.println(cart);
    }

    public void clearCart(String userId) {
        Cart cart = cartRepo.get(userId);
        if (cart != null) {
            // Release all reservations
            cart.getItems().forEach((pid, item) ->
                    inventoryService.releaseReservation(pid, item.getQuantity(), userId));
            cart.clear();
        }
        cartRepo.clear(userId);
    }
}
