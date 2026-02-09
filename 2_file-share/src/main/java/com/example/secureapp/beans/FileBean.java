package com.example.secureapp.beans;

import com.example.secureapp.model.SharedFile;
import com.example.secureapp.model.User;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.security.enterprise.SecurityContext;
import jakarta.security.enterprise.identitystore.Pbkdf2PasswordHash;
import jakarta.inject.Inject;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

@Named
@ApplicationScoped
public class FileBean {
    private static final String DATA_FILE = System.getProperty("user.home") + File.separator + "fileshare_data.json";
    
    private Map<String, User> userDb = new HashMap<>(); 
    private List<SharedFile> allFiles = new ArrayList<>();

    private boolean secureMode;

    private static final String UPLOAD_DIR = System.getProperty("user.home") + File.separator + "fileshare_uploads" + File.separator;

    @Inject
    private Pbkdf2PasswordHash passwordHasher;

    @Inject
    private SecurityContext securityContext;

    @PostConstruct
    public void init() {
        // Ensure the behaviour matches secure VS unsafe version
        loadSecurityConfig();

        // Ensure the physical directory exists
        File dir = new File(UPLOAD_DIR);
        if (!dir.exists()) dir.mkdirs();
        loadData();
        // Initial setup if file is empty
        if (userDb.isEmpty()) {
            // userDb.put("admin", "Uadmin123");
            userDb.put("admin", new User("admin", "Uadmin123", "ADMIN"));
            saveData();
        }
    }

    /**
     * Loads the application security settings from the build-time configuration file.
     * * <p>This method implements <b>Build-Time Logic Injection</b>. It reads the 
     * {@code config.properties} file, which is processed by the Maven Resource Filtering 
     * plugin during the build. This allows the application to toggle between the
     * 'Unsafe' and 'Secure' operational modes without code changes.</p>
     * * @see <a href="https://maven.apache.org/plugins/maven-resources-plugin/examples/filter-resources.html">
     * Maven Resource Filtering</a>
     */
    private void loadSecurityConfig() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            Properties prop = new Properties();
            if (input != null) {
                prop.load(input);
                this.secureMode = Boolean.parseBoolean(prop.getProperty("app.security.secureMode"));
            } else {
                   this.secureMode = false; // Fallback for unsafe
            }//if
        } catch (Exception ex) {
            this.secureMode = false;
        }
    }

    /**
     * Registers a new user.
     * @param user Unique identifier for the user.
     * @param pass The cleartext password provided during registration.
     * @return true if succes, false otherwise
     */
    public boolean register(String user, String pass) {
        // Don't mess the DB by registering the same name multiple time
        if (userDb.containsKey(user)) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Registration Failed", "User '" + user + "' is already registered."));
            return false;
        }//if

        String hashedPassword;

        if (this.secureMode) {
            // SECURE: Generate a salted PBKDF2 hash
            // The salt is embedded in the returned string automatically
            hashedPassword = "S"+passwordHasher.generate(pass.toCharArray());
        } else {
            // UNSAFE: Store exactly what the user typed
            hashedPassword = "U"+pass;
        }//if

        // userDb.put(user, hashedPassword);
        userDb.put(user, new User(user, hashedPassword, "USER"));
        saveData(); // Persist change
        return true;
   }

    /**
     * Handle a file to be stored on disk.
     * @param name Name of the file as uploaded.
     * @param owner Name of the owner of the file (ownership is part of the security scheme).
    */
    public void uploadFile(String name, String owner) {
        allFiles.add(new SharedFile(UUID.randomUUID().toString().substring(0,5), name, owner));
        saveData(); // Persist change
    }

    /**
     * Logic for State Persistence.
    */ 
    private void saveData() {
        try (Jsonb jsonb = JsonbBuilder.create()) {
            Map<String, Object> wrapper = new HashMap<>();
            wrapper.put("users", userDb);
            wrapper.put("files", allFiles);
            String json = jsonb.toJson(wrapper);
            Files.write(Paths.get(DATA_FILE), json.getBytes());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

   /**
     * Simulate database persistance for this demo project: load data in memory from a file
   */
   private void loadData() {
        File file = new File(DATA_FILE);
        if (!file.exists()) return;

        try (Jsonb jsonb = JsonbBuilder.create()) {
            String content = new String(Files.readAllBytes(file.toPath()));
            // Simpler approach for demo: deserialize a wrapper object
            DataWrapper data = jsonb.fromJson(content, DataWrapper.class);
            this.userDb = data.getUsers();
            this.allFiles = data.getFiles();
        } catch (Exception e) {
            System.err.println("Could not load data: " + e.getMessage());
        }
    }

    /**
      * Inner class helper for JSON structure.
    */
    public static class DataWrapper {
        private Map<String, User> users = new HashMap<>(); 
        private List<SharedFile> files = new ArrayList<>();
        public Map<String, User> getUsers() { return users; }
        public void setUsers(Map<String, User> users) { this.users = users; }
        public List<SharedFile> getFiles() { return files; }
        public void setFiles(List<SharedFile> files) { this.files = files; }
    }
    
    /**
     * Return the list of files owned or shared by the given user (with relevant status).
     * @param user Name a user of the app.
     * @return List of the files owned or sharedby this user
    */
    public List<SharedFile> getFilesForUser(String user) {
        if (user == null) return new ArrayList<>();
        List<SharedFile> results = new ArrayList<>();
        for (SharedFile f : allFiles) {
            // Unsafe logic: show if owner or if shared
            if (f.getOwnerName().equals(user) || f.getSharedWith().contains(user)) {
                results.add(f);
            }//if
        }//for
        return results;
    }

    /**
     * Searches for a file by its unique identifier and initiates the download stream.
     * * <p>This method acts as the entry point for anonymous downloads (from the index page).
     * It locates the {@link SharedFile} metadata and delegates to the {@code download} 
     * method, which enforces the security policy defined by the 'secure' profile.</p>
     * @param id The unique UUID token associated with the file.
     * @param currentUsername The username of the authenticated requester, 
     * or {@code null} if the request is anonymous.
     * @return {@code null} to stay on the current view, as the response is handled 
     * by the file stream.
     */
    public String findById(String id, String currentUsername) {
        if (id == null || id.trim().isEmpty()) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN, "Input Required", "Please enter a File ID."));
            return null;
        }//if

        SharedFile record = allFiles.stream()
                .filter(f -> f.getId() != null && f.getId().equals(id))
                .findFirst()
                .orElse(null);

        if (record == null) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Invalid File ID", "The file ID " + id + " does not exist."));
            return null; 
        }//if

        // Call the existing download method to stream the file!
        download(record, currentUsername);
        
        return null; // download() calls responseComplete(), so JSF stops here.
    }

    /**
     * Verify if the user is a valid user and subsequencely if the password matches.
     * @param username Name a user of the app.
     * @param password Provided password.
     * @return true if the logged in, false otherwise
    */
    public boolean validateLogin(String username, String password) {
        User user = userDb.get(username);
    
        // 1. Check if user exists
        //if (!userDb.containsKey(username)) {
        if (user == null) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Login Failed", "User '" + username + "' does not exist."));
            return false;
        }//if
        
        // 2. Check if password matches
        // String stored = userDb.get(username);
        String stored = user.getPassword();
        if (stored == null) {
            System.err.println("CRITICAL: Password for user [" + username + "] is NULL in memory.");
            return false; 
        }//if
        if (stored.startsWith("S")) {
            String actualHash = stored.substring(1);
            try {
                return passwordHasher.verify(password.toCharArray(), actualHash);
            } catch (Exception e) {
                FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Login Failed", "Incorrect password for user '" + username + "'."));
                return false;
            }
        }
        else if (!stored.substring(1).equals(password)) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Login Failed", "Incorrect password for user '" + username + "'."));
            return false;
        }//if
        
        return true;
    }    

    /**
     * Handle the uploading of a file by an app user.
     * @param file The file that is being uploaded
     * @param owner Name the user of the app who uploaded this file.
    */
   public void handleUpload(jakarta.servlet.http.Part file, String owner) {
        // 1. Check if the file part is null or if no file was actually selected
        if (file == null || file.getSubmittedFileName() == null || file.getSubmittedFileName().isEmpty()) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN, "Upload Error", "Please select a file to upload."));
            return;
        }//if

        // 2. Check if the file size  is valid
        if (file.getSize() <= 0) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Upload Error", "The selected file is empty."));
            return;
        }//if

        try {
            String token = UUID.randomUUID().toString();
            String originalName = file.getSubmittedFileName();
            
            file.write(UPLOAD_DIR + token);
            
            allFiles.add(new SharedFile(token, originalName, owner));
            saveData();
            
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Success", "File uploaded successfully."));
                
        } catch (IOException e) {
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Server Error", "Could not save the file."));
            e.printStackTrace();
        }
    }

    /**
     * Streams a file to the client browser.
     * UNSAFE : no ownership control.
     * SECURE : stream only after verifying ownership.
     * @param record The metadata object of the file to be downloaded.
     * @param currentUsername The username of the person requesting the file.
     * @throws SecurityException If the user attempts to download a file they do not own.
     */
    public void download(SharedFile record, String currentUsername) {
        if (record == null) return;

        if (this.secureMode) {
            // SECURITY LOGIC (IDOR Mitigation):
            // We allow access ONLY if one of these conditions is met:
            boolean isOwner = record.getOwnerName().equals(currentUsername);
            
            // Deliver is allowed if shared
            boolean isShared = record.getSharedWith() != null && record.getSharedWith().contains(currentUsername);
            
            // Deliver if unique ID is known (Anonymous/Public access)
            // Note: Full logic implementation supposes authorization for public links on top of knowing the 128-bit UUID (i.e. same as for GDrive).
            boolean isPublicAccess = (currentUsername == null);

            if (!isOwner && !isShared && !isPublicAccess) {
                FacesContext.getCurrentInstance().addMessage(null, 
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Access Denied", "You do not have permission to access this resource."));
                return;
            }//if
        }//if

        FacesContext facesContext = FacesContext.getCurrentInstance();
        ExternalContext externalContext = facesContext.getExternalContext();

        try {
            // Path matches your upload directory
            File file = new File(UPLOAD_DIR + record.getId());
            
            if (!file.exists()) {
                facesContext.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "File not found on disk."));
                return;
            }//if

            externalContext.responseReset();
            // Set the content type (e.g., application/pdf)
            externalContext.setResponseContentType(externalContext.getMimeType(record.getOriginalName()));
            // Set the original filename for the user
            externalContext.setResponseHeader("Content-Disposition", "attachment;filename=\"" + record.getOriginalName() + "\"");
            externalContext.setResponseContentLength((int) file.length());

            try (InputStream input = new FileInputStream(file);
                OutputStream output = externalContext.getResponseOutputStream()) {
                input.transferTo(output);
            }

            // CRITICAL: Tells JSF the response is complete so it doesn't render HTML into the file
            facesContext.responseComplete();
        } catch (IOException e) {
            e.printStackTrace();
            facesContext.addMessage(null, new FacesMessage("Download failed: " + e.getMessage()));
        }
    }

    /**
     * Summary of file distribution across all registered accounts.
     * * <p>This method performs an aggregation of the internal {@code allFiles} collection 
     * to determine the storage footprint of each identity in the system. It is 
     * primarily used by the Administrator Dashboard to monitor resource usage.</p>
     * * @return A {@link List} of {@link UserStats} objects representing the 
     * mapping between usernames and their total owned file count.
     * @see UserStats
     * @see SharedFile
     */
    public List<UserStats> getUserStatistics() {
        // SECURE MODE: Check for the 'ADMIN' role
        if (this.secureMode) {
            if (!securityContext.isCallerInRole("ADMIN")) {
                FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Security Violation", "Insufficient Privileges."));
                return new ArrayList<>(); // Return empty to protect data
            }//if
        }//if

        List<UserStats> stats = new ArrayList<>();

        for (String username : userDb.keySet()) {
            long count = allFiles.stream()
                    .filter(f -> f.getOwnerName().equals(username))
                    .count();
            stats.add(new UserStats(username, (int) count));
        }//for
        return stats;
    }

    /**
     * Delete a user of the application.
     * @param username Name of the user to be deleted
    */
    public void deleteUser(String username) {
        // Prevent deleting the admin
        if ("admin".equals(username)) return; 

        // TODO for SECURE: Check if deleteuser is called by ADMIN

        // Remove user from DB
        userDb.remove(username);
        
        // Cleanup: Remove the physical files and metadata owned by this user
        Iterator<SharedFile> it = allFiles.iterator();
        while (it.hasNext()) {
            SharedFile f = it.next();
            if (f.getOwnerName().equals(username)) {
                File physicalFile = new File(UPLOAD_DIR + f.getId());
                if (physicalFile.exists()) physicalFile.delete();
                it.remove();
            }//if
        }//while
        saveData();
        FacesContext.getCurrentInstance().addMessage(null, 
            new FacesMessage("User " + username + " and their files have been deleted."));
    }

    /**
     * Simple Helper Class (Static Inner Class).
    */
    public static class UserStats {
        private String name;
        private int fileCount;
        public UserStats(String name, int fileCount) { this.name = name; this.fileCount = fileCount; }
        public String getName() { return name; }
        public int getFileCount() { return fileCount; }
    }

}