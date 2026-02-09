package com.example.hibernate.model;

import java.io.Serializable;
import jakarta.persistence.*;

/**
 * Represents a user of the application. 
 */
@Entity
@Table(name = "users")
public class User implements Serializable{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    private String password;
    private String role;

    @ManyToOne(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "group_id")
    private UserGroup group;    

    /**
     * User constructor
     */
    public User() {}

    /**
     * User constructor
     */
    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    /**
     * User constructor
     */
    public User(String username) {
        this.username = username;
        this.role = "USER"; // By default
    }
    
    /**
     * Compare 2 Users
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        User user = (User) o;
        // DANGER: Objects.equals(null, null) returns TRUE
        return java.util.Objects.equals(id, user.id);
    }

    /**
     * Override the Hascode used in Set
     */
    @Override
    public int hashCode() {
        // Both return 0 if id is null, forcing a collision in the Set
        return java.util.Objects.hashCode(id);
    }

    // Getters and Setters
    public Long getId() { return id; }    
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public UserGroup getGroup() { return group; }
    public void setGroup(UserGroup group) { this.group = group; }
}