package com.ecommerce.repository;

import com.ecommerce.model.Cart;
import java.util.concurrent.ConcurrentHashMap;

public class CartRepository {
    private final ConcurrentHashMap<String, Cart> carts = new ConcurrentHashMap<>();

    public Cart getOrCreate(String userId) {
        return carts.computeIfAbsent(userId, Cart::new);
    }

    public Cart get(String userId) {
        return carts.get(userId);
    }

    public void clear(String userId) {
        carts.remove(userId);
    }
}
