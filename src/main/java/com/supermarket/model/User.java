package com.supermarket.model;

public class User {
    private int id;
    private String fullName;
    private String username;
    private String roleName;
    private boolean active;

    public User(int id, String fullName, String username, String roleName, boolean active) {
        this.id = id;
        this.fullName = fullName;
        this.username = username;
        this.roleName = roleName;
        this.active = active;
    }

    public int getId() { return id; }
    public String getFullName() { return fullName; }
    public String getUsername() { return username; }
    public String getRoleName() { return roleName; }
    public boolean isActive() { return active; }
}
