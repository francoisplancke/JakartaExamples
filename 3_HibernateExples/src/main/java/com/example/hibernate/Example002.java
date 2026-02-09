package com.example.hibernate;

import com.example.hibernate.model.File;
import com.example.hibernate.model.User;
import com.example.hibernate.model.FileShare;
import com.example.hibernate.model.PermissionLevel;
import jakarta.persistence.*;
import java.util.List;

/**
 * Example002: Fix the Duplication Bug, then demonstrate Managed VS Non-Managed
 */
public class Example002 {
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
     * @param user The instance of User of the user uploading the File
     * @param fileName The original name of the file with its extension
     * @param size The size of the file in Kb
     * @return The newly created instance of the File Object
    */
    public static File uploadFile(User user, String fileName, int size) {
        return new File(fileName, size, user);
    }

    /**
     * Share a file with a user by creating a FileShare link.
     * @param file The reference to the file object to be shared
     * @param recipient The instance of USer of the user you want to share this file with
     * @param level The rights you give to the recipient on this File. The PermissionLevelThe could be ether READ, WRITE, or OWNER
     * @return the FileShare instance of the object 
     */
    public static FileShare shareFile(File file, User recipient, PermissionLevel level) {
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
     * Check Users' password (check if changes are persisted or not) .
     * @param emf Hibernate Entity Manager Factory
     */
    private static void verifyDatabase(EntityManagerFactory emf) {
        EntityManager em = emf.createEntityManager();
        User dbUser = em.find(User.class, em.createQuery("SELECT MAX(u.id) FROM User u", Long.class).getSingleResult());
        System.out.println("\n--- VERIFY DB STATE ---");
        System.out.println("User: " + dbUser.getUsername() + " | Password in MySQL: " + dbUser.getPassword());
        em.close();
    }

    /**
     * Main entry point
     * @param args Command line parameters
     */
    public static void main(String[] args) {
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("FileSharePU");
        EntityManager em = emf.createEntityManager();

        try {
            // Start from a clean Database
            em.getTransaction().begin();
            cleanDatabase(em);
            em.getTransaction().commit();

            // ****************************** //
            // ***Fix the duplication Bug *** //
            // ****************************** //
            em.getTransaction().begin();

            // 1. Sequence of events
            System.out.println("Step 1: Creating 2 users...");
            User bob = createUser("Bob", "pass123", "USER");
            User alice = createUser("Alice", "pass123", "USER");

            System.out.println("Step 2: Bob uploads a report...");
            File report = uploadFile(bob, "report.pdf", 10);

            System.out.println("Step 3: Bob shares the report with Alice...");
            FileShare relation = shareFile(report, alice, PermissionLevel.WRITE);

            // 2. Persisting - This is where the "Identity" problem manifests
            em.persist(bob); 
            em.persist(alice); 
            em.persist(report); 
            em.persist(relation);

            em.getTransaction().commit();

            // 3. Print results
            printDatabaseState(em);

            // ****************************** //
            // *** Managed VS Non-Managed *** //
            // ****************************** //
            // --- STEP 1: PERSIST (Transient -> Managed) ---
            System.out.println("Step 1: Create user Lea and commit");
            em.getTransaction().begin();
            User lea = new User("Lea", "pass123", "USER");
            em.persist(lea); 
            em.getTransaction().commit();
            verifyDatabase(emf);

            // --- STEP 2: DETACH (Managed -> Detached) ---
            System.out.println("Step 2: Detach Lea. Change pwd to pass456. Commit & verify DB");
            em.getTransaction().begin();
            em.detach(lea); // Hibernate stops tracking this object
            lea.setPassword("pass456"); // Change made in Java memory ONLY
            em.getTransaction().commit(); // No SQL UPDATE will be sent!
            verifyDatabase(emf);

            // --- STEP 3: MERGE (Detached -> Managed) ---
            System.out.println("Step 3: Merge User Lea. Change pwd to pass789. Commit & verify DB");
            em.getTransaction().begin();
            User managedLea = em.merge(lea); // Re-attach Lea to the context
            managedLea.setPassword("pass789"); // Change made to a Managed object
            em.getTransaction().commit(); // SQL UPDATE sent here!
            verifyDatabase(emf);
        } finally {
            em.close();
            emf.close();
        }
    }

}