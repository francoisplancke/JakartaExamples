package com.example.hibernate;

import com.example.hibernate.model.File;
import com.example.hibernate.model.User;
import com.example.hibernate.model.FileShare;
import com.example.hibernate.model.PermissionLevel;
import jakarta.persistence.*;
import java.util.List;

/**
 * Example01: Modular demonstration of the Duplication Bug.
 * Each method creates a NEW Java object. 
 * Since No ID = New Row, we end up with duplicate users.
 */
public class Example001 {
    /**
     * Create a new user.
     * @param userName A string that represents the name of the user
     * @param password The password of the user in clear text
     * @param role The role of the user: "USER", or "ADMIN" (to be extended in the future)
     * @return The newly created intance of the User Object
     */
    public static User createUser(String userName, String password, String role) {
        return new User(userName, password, role);
    }

    /**
     * Simulates an upload a file  
     * @param OwnerName The name of the user uploading the File
     * @param fileName The original name of the file with its extension
     * @param size The size of the file in Kb
     * @return The newly created instance of the File Object
     */
    public static File uploadFile(String OwnerName, String fileName, int size) {
        User localUser = new User(OwnerName); 
        return new File(fileName, size, localUser);
    }

    /**
     * Share a file with a user by creating a FileShare link.
     * BUG DEMONSTRATION: Instead of fetching the existing User from the DB,
     * we create a NEW User object for the recipient.
     * @param file The reference to the file object to be shared
     * @param recipientName The name of the user you want to share this file with
     * @param level The rights you give to the recipient on this File. The PermissionLevelThe could be ether READ, WRITE, or OWNER
     * @return the FileShare instance of the object 
     */
    public static FileShare shareFile(File file, String recipientName, PermissionLevel level) {
        // We create a NEW recipient object in memory
        User recipient = new User(recipientName); 
        
        // We return a link between the File and this new User object
        return new FileShare(file, recipient, level);
    }

    /**
     * Display database state
     * @param em Hibernate entity manager
     */
    public static void printDatabaseState(EntityManager em) {
        List<File> files = em.createQuery("SELECT f FROM File f", File.class).getResultList();
        System.out.println("\n--- DATABASE CONTENT: Files ---");
        for (File f : files) {
            System.out.println("File: " + f.getFileName() + " | Owner: " + f.getOwner().getUsername() + " | Owner DB ID: " + f.getOwner().getId());
        }
        List<User> users = em.createQuery("SELECT u FROM User u", User.class).getResultList();
        System.out.println("\n--- DATABASE CONTENT: Users ---");
        for (User u : users) {
            System.out.println("Id: " + u.getId() + " | User: " + u.getUsername() + " | Pass: " + u.getPassword() + " | Role: " + u.getRole());
        }
    }

    /**
     * Cleans the database to ensure a fresh start for the demonstration.
     * Rule: Delete child records (Files) before parent records (Users).
     * @param em Hibernate entity manager
     */
    public static void cleanDatabase(EntityManager em) {
        System.out.println("Cleaning database...");
        em.createQuery("DELETE FROM FileShare").executeUpdate();

        // Delete all Files first (Child table)
        em.createQuery("DELETE FROM File").executeUpdate();
        
        // Delete all Users (Parent table)
        em.createQuery("DELETE FROM User").executeUpdate();
        
        System.out.println("Database is clean.\n");
    }

    /**
     * Main entry point
     * @param args Command line parameters
     */
    public static void main(String[] args) {
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("FileSharePU");
        EntityManager em = emf.createEntityManager();

        try {
            em.getTransaction().begin();
            cleanDatabase(em);
            em.getTransaction().commit();


            em.getTransaction().begin();

            // 1. Sequence of events
            System.out.println("Step 1: Creating 2 users...");
            User bob = createUser("Bob", "pass123", "USER");
            User alice = createUser("Alice", "pass123", "USER");

            System.out.println("Step 2: Bob uploads a report...");
            File report = uploadFile("Bob", "report.pdf", 10);

            System.out.println("Step 3: Bob shares the report with Alice...");
            FileShare relation = shareFile(report, "Alice", PermissionLevel.WRITE);

            // 2. Persisting - This is where the "Identity" problem manifests
            em.persist(bob); 
            em.persist(alice); 
            em.persist(report); 
            em.persist(relation);

            em.getTransaction().commit();

            // 3. Print results
            printDatabaseState(em);

        } finally {
            em.close();
            emf.close();
        }
    }

}