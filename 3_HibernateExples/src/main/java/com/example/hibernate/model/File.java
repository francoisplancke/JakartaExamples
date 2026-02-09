package com.example.hibernate.model;

import java.io.Serializable;
import jakarta.persistence.*;

/**
 * Represents a file uploaded by a user.
 * Demonstrates the Many-to-One relationship where a File must have an owner.
 */
@Entity
@Table(name = "files")
public class File implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String fileName;
    private int sizeKb;

    @ManyToOne(optional = false, cascade = CascadeType.PERSIST)
    private User owner;

    @ManyToOne(optional = false, cascade = CascadeType.PERSIST)
    private User lastModifiedBy;

    protected File() {}

    public File(String fileName, int sizeKb, User owner) {
        this.fileName = fileName;
        this.sizeKb = sizeKb;
        this.owner = owner;
        this.lastModifiedBy = owner; // At first, its creator is the one
    }

    // Getters and Setters
    public Long getId() { return id; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public int getSizeKb() { return sizeKb; }
    public void setSizeKb(int sizeKb) { this.sizeKb = sizeKb; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public User getLastModifiedBy() { return lastModifiedBy; }
    public void setLastModifiedBy(User user) { this.lastModifiedBy = user; }
}