package com.ecommerce.model;

public class User {
    private String userId;
    private String name;
    private boolean flagged;

    public User(String userId, String name) {
        this.userId = userId;
        this.name = name;
        this.flagged = false;
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public boolean isFlagged() { return flagged; }
    public void setFlagged(boolean flagged) { this.flagged = flagged; }

    @Override
    public String toString() {
        return String.format("[%s] %s%s", userId, name, flagged ? " ⚠ FLAGGED" : "");
    }
}
