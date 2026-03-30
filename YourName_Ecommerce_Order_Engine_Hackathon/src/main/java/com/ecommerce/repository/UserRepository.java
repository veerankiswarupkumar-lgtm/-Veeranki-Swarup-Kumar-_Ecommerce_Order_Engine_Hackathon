package com.ecommerce.repository;

import com.ecommerce.model.User;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class UserRepository {
    private final Map<String, User> users = new ConcurrentHashMap<>();

    public UserRepository() {
        // Pre-seed some users
        save(new User("U1", "Alice"));
        save(new User("U2", "Bob"));
        save(new User("U3", "Charlie"));
    }

    public void save(User user) {
        users.put(user.getUserId(), user);
    }

    public Optional<User> findById(String id) {
        return Optional.ofNullable(users.get(id));
    }

    public Collection<User> findAll() {
        return users.values();
    }

    public boolean exists(String id) {
        return users.containsKey(id);
    }
}
