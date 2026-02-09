package com.example.hibernate.model;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.*;

/**
 * Represents a file shared by owner to another user.
 * Demonstrates the Many-to-Many relationship where a File can be shared to different users, 
 * while a user can be shared different files
 */
@Entity
@Table(
    name = "file_shares",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"file_id", "shared_with_id"}
    )
)
public class FileShare {
    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false, cascade = CascadeType.PERSIST)
    private File file;

    @ManyToOne(optional = false, cascade = CascadeType.PERSIST)
    private User sharedWith;

    @Enumerated(EnumType.STRING)
    private PermissionLevel permission;

    private Instant sharedAt = Instant.now();

    protected FileShare() {}

    public FileShare(File file, User sharedWith, PermissionLevel permission) {
        this.file = Objects.requireNonNull(file);
        this.sharedWith = Objects.requireNonNull(sharedWith);
        this.permission = permission;
    }
}
