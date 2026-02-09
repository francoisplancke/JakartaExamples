package com.example.secureapp.model;

import java.io.Serializable;

/**
 * Represents a user of the application. 
 * <p>In UNSAFE mode, the {@code password} field stores clear text, 
 * <p>In SECURE mode, the {@code password} field stores a PBKDF2 salted hash,
 * preventing credential theft in the event of a data breach.</p>
 */
public class User implements Serializable{
    private String username;
    private String password;
    private String role;
    
    public User() {}

    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }
    
    // Getters and Setters
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}