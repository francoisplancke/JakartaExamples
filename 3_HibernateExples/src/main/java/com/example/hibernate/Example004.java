    package com.example.hibernate;

    import com.example.hibernate.model.File;
    import com.example.hibernate.model.User;
    import com.example.hibernate.model.FileShare;
    import com.example.hibernate.model.PermissionLevel;
    import jakarta.persistence.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

    /**
     * Show how the persistence is lost between transactions. 
     */
    public class Example004 {
        /**
         * Display database state
         * @param em Hibernate entity manager
         */
        public static void printDatabaseState(EntityManager em) {
            List<File> files = em.createQuery("SELECT f FROM File f", File.class).getResultList();
            System.out.println("\n\n\n****** DATABASE CONTENT: Files ******");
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
         * Main entry point
         * @param args Command line parameters
         */
        public static void main(String[] args) {
            EntityManagerFactory emf = Persistence.createEntityManagerFactory("FileSharePU");
            EntityManager em = emf.createEntityManager();
            
            try {

                // 1. Create two logically different users
                User u1 = new User("Donald", "pass1", "IMPERATOR");
                User u2 = new User("Nicolás", "pass2", "DICTATOR");

                // 2. Add them to a Java Set
                Set<User> userSet = new HashSet<>();
                userSet.add(u1);
                userSet.add(u2);

                // --- THE TRAP ---
                // Since both IDs are currently NULL, hashCode() returns 0 for both.
                // The Set thinks u1.equals(u2) is TRUE.
                System.out.println("Set size before persistence: " + userSet.size()); 
                // Prints: 1 (u2 was rejected because the set thinks she is Victor!)

                em.getTransaction().begin();
                for (User u : userSet) {
                    em.persist(u);
                }
                em.getTransaction().commit();

                // Result: OMG Nicolas is missing from the DB entirely!
                printDatabaseState(em);
            } finally {
                em.close();
                emf.close();
            }
        }

    }