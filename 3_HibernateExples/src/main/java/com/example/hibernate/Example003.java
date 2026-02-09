    package com.example.hibernate;

    import com.example.hibernate.model.File;
    import com.example.hibernate.model.User;
    import com.example.hibernate.model.FileShare;
    import com.example.hibernate.model.PermissionLevel;
    import jakarta.persistence.*;
    import java.util.List;

    /**
     * Show how the persistence is lost between transactions. 
     */
    public class Example003 {
    
        /**
         * Retrieves the database ID of a User based on their unique username.
         * Returns null if the user is not found.
         * @param em Hibernate entity manager
         * @param userName A string that represents the name of the user
         * @return The Unique Id of the User in the Database
         */
        public static Long getUserIdByName(EntityManager em, String userName) {
            try {
                return em.createQuery("SELECT u.id FROM User u WHERE u.username = :name", Long.class)
                        .setParameter("name", userName)
                        .getSingleResult();
            } catch (NoResultException e) {
                System.out.println("Warning: User '" + userName + "' not found.");
                return null;
            }
        }

        /**
         * Retrieves the database ID of a File based on its filename.
         * Note: If multiple files have the same name, this will throw an exception.
         * @param fileName The original name of the file with its extension
         * @param em Hibernate entity manager
         * @return The Unique Id of the File in the Database
         */
        public static Long getFileIdByName(EntityManager em, String fileName) {
            try {
                return em.createQuery("SELECT f.id FROM FileEntity f WHERE f.fileName = :name", Long.class)
                        .setParameter("name", fileName)
                        .getSingleResult();
            } catch (NoResultException e) {
                System.out.println("Warning: File '" + fileName + "' not found.");
                return null;
            }
        }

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
         * Main entry point
         * @param args Command line parameters
         */
        public static void main(String[] args) {
            EntityManagerFactory emf = Persistence.createEntityManagerFactory("FileSharePU");
            EntityManager em = emf.createEntityManager();
            
            try {

                // In This transaction, Bob is creating a new file
                // All the Objects are properly managed
                
                EntityTransaction tx1 = em.getTransaction();
                tx1.begin();

                // Get Bob and Alice as managed object
                long userId = getUserIdByName(em, "bob");
                User bob = em.find(User.class, userId);
                userId = getUserIdByName(em, "alice");
                User alice = em.find(User.class, userId);

                File file = uploadFile(bob, "example003.pdf", 9096);
                FileShare share = new FileShare(file, alice, PermissionLevel.WRITE);

                em.persist(file);
                em.persist(share);
                tx1.commit(); // persistence context ends 

                // Do some more code here...
                printDatabaseState(em);

                // In This transaction, Alice update the LastModifiedBy
                EntityTransaction tx2 = em.getTransaction();
                tx2.begin();

                file.setLastModifiedBy(alice);
                em.persist(file); // <- danger

                tx2.commit();

                // Check what happened in the database
                printDatabaseState(em);
            } finally {
                em.close();
                emf.close();
                com.mysql.cj.jdbc.AbandonedConnectionCleanupThread.checkedShutdown();
            }
        }

    }