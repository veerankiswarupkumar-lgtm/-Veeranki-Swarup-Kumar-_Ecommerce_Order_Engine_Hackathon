package com.ecommerce.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LoggingService {
    private final List<String> logs = Collections.synchronizedList(new ArrayList<>());
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void log(String message) {
        String entry = "[" + LocalDateTime.now().format(FMT) + "] " + message;
        logs.add(entry);
        // Optionally print to console for real-time visibility
        // System.out.println("  LOG: " + entry);
    }

    public void printAll() {
        if (logs.isEmpty()) {
            System.out.println("  No logs found.");
            return;
        }
        logs.forEach(l -> System.out.println("  " + l));
    }

    public List<String> getLogs() {
        return Collections.unmodifiableList(logs);
    }
}
