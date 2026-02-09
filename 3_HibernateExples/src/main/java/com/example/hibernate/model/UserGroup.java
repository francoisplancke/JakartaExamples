
package com.example.hibernate.model;

import jakarta.persistence.*;

/**
 * Represents a group of users: can be used to share one file to many users in one click
*/
@Entity
@Table(name = "user_groups")
public class UserGroup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    public UserGroup() {} // Essential for Hibernate
    
    public UserGroup(String name) {
        this.name = name;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
