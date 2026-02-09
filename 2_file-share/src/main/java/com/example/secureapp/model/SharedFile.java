package com.example.secureapp.model;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>Represents a file resource within the system, including its metadata 
 * and access control configurations.</p>
 * * <p>In this security demo, this class serves as the target for <b>Object-Level 
 * Authorization</b> checks. It maintains the relationship between a resource 
 * and its legitimate owner, as well as a list of authorized recipients.</p>
 * * @author Alexian Plancke / FIT Brno
 */

public class SharedFile { 
    /**
     * A unique, non-sequential identifier (UUID) used as a capability token 
     * for anonymous downloads.
     */
    private String id; // The "File ID" for anonymous download
    /**
     * Name of the file as uploaded by user.
     */
    private String name;
    /**
     * The username which is also the use identifier of the one that uploaded 
     * the file and holds primary administrative rights over it.
     */
    private String ownerName;
    private int sizeKb;
    /**
     * The <b>Access Control List (ACL)</b> containing the usernames of 
     * registered users granted permission to view or download this file.
     */    
    private List<String> sharedWith = new ArrayList<>(); // List of usernames

    public SharedFile() {}

    /**
     * Minimal constructor for creating a new file record (for upward 
     * compatility).
     * @param id The generated unique ID.
     * @param name The display name of the file.
     * @param ownerName The creator of the resource.
     */
    public SharedFile(String id, String name, String ownerName) {
        this.id = id;
        this.name = name;
        this.ownerName = ownerName;
        this.sizeKb = 0;
    }

    /**
     * Full constructor for persistence restoration.
     * @param id The unique ID.
     * @param name The display name.
     * @param ownerName The owner's username.
     * @param sizeKb File size in Kilobytes.
     */
    public SharedFile(String id, String name, String ownerName, int sizeKb) {
        this.id = id;
        this.name = name;
        this.ownerName = ownerName;
        this.sizeKb = sizeKb;
    }

    // Getters and Setters
    /** @return The token used for IDOR-resistant direct access. */
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getOriginalName() { return name; }
    public void setOriginalName(String name) { this.name = name; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public int getSizeKb() { return sizeKb; }
    public void setSizeKb(int sizeKb) { this.sizeKb = sizeKb; }
    /**
     * @return The list of usernames authorized to access this specific object.
     */
    public List<String> getSharedWith() { return sharedWith; }
    public void setSharedWith(List<String> sharedWith) { this.sharedWith = sharedWith; }
    
}