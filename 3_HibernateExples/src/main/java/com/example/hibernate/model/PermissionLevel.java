package com.example.hibernate.model;

/**
 * Defines the access rights a user has over a shared file within the application.
 * <p>
 * These permissions are used by the Security Filter and FileBean logic to prevent 
 * Insecure Direct Object Reference (IDOR) vulnerabilities by ensuring the 
 * authenticated user has the appropriate authorization for the requested action.
 * </p>
 * @see com.example.hibernate.model.FileShare
 */
public enum PermissionLevel {
    /**
     * Minimal access: allows the user to view metadata and download the file.
     */
    READ,

    /**
     * Enhanced access: allows the user to modify file content or metadata.
     */
    WRITE,

    /**
     * Full access: the user who uploaded the file. Only the owner (or an ADMIN) 
     * can delete the file or manage the Access Control List (ACL).
     */
    OWNER
}