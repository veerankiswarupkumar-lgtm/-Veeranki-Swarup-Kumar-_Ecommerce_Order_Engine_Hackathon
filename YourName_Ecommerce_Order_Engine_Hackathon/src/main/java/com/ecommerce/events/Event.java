package com.ecommerce.events;

import java.time.LocalDateTime;

public class Event {
    private final String type;
    private final String payload;
    private final LocalDateTime timestamp;

    public Event(String raw) {
        // format: TYPE:payload
        int colon = raw.indexOf(':');
        if (colon >= 0) {
            this.type = raw.substring(0, colon);
            this.payload = raw.substring(colon + 1);
        } else {
            this.type = raw;
            this.payload = "";
        }
        this.timestamp = LocalDateTime.now();
    }

    public String getType() { return type; }
    public String getPayload() { return payload; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return "[" + timestamp + "] EVENT: " + type + " | " + payload;
    }
}
