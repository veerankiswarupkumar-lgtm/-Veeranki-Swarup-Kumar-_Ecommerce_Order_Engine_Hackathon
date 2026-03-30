package com.ecommerce.service;

import com.ecommerce.exception.CustomException;
import com.ecommerce.model.Product;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.utils.Validator;

import java.util.Collection;

public class ProductService {
    private final ProductRepository productRepo;
    private final LoggingService logger;

    public ProductService(ProductRepository productRepo, LoggingService logger) {
        this.productRepo = productRepo;
        this.logger = logger;
    }

    public Product addProduct(String id, String name, double price, int stock) {
        if (!Validator.isValidProductId(id)) throw new CustomException("INVALID_ID", "Product ID cannot be empty.");
        if (productRepo.exists(id)) throw new CustomException("DUPLICATE_ID", "Product ID already exists: " + id);
        if (!Validator.isValidPrice(price)) throw new CustomException("INVALID_PRICE", "Price must be >= 0.");
        if (!Validator.isValidStock(stock)) throw new CustomException("INVALID_STOCK", "Stock cannot be negative.");

        Product p = new Product(id, name, price, stock);
        productRepo.save(p);
        logger.log("Product added: " + id + " '" + name + "' price=₹" + price + " stock=" + stock);
        return p;
    }

    public Product getProduct(String id) {
        return productRepo.findById(id)
                .orElseThrow(() -> new CustomException("NOT_FOUND", "Product not found: " + id));
    }

    public void updateStock(String id, int newStock) {
        Product p = getProduct(id);
        if (newStock < 0) throw new CustomException("INVALID_STOCK", "Stock cannot be negative.");
        p.setStock(newStock);
        logger.log("Stock updated: " + id + " → " + newStock);
    }

    public Collection<Product> getAllProducts() {
        return productRepo.findAll();
    }

    public void printAll() {
        Collection<Product> all = productRepo.findAll();
        if (all.isEmpty()) { System.out.println("  No products found."); return; }
        all.forEach(p -> System.out.println("  " + p));
    }
}
