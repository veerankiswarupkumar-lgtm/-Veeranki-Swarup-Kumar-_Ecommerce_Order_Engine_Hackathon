package com.ecommerce.repository;

import com.ecommerce.model.Product;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ProductRepository {
    private final Map<String, Product> products = new ConcurrentHashMap<>();

    public boolean save(Product product) {
        if (products.containsKey(product.getId())) return false;
        products.put(product.getId(), product);
        return true;
    }

    public Optional<Product> findById(String id) {
        return Optional.ofNullable(products.get(id));
    }

    public Collection<Product> findAll() {
        return products.values();
    }

    public boolean exists(String id) {
        return products.containsKey(id);
    }
}
