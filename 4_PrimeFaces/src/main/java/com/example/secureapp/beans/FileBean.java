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
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.file.UploadedFile;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.text.MessageFormat;

@Named
@ApplicationScoped
public class FileBean {
    private static final String DATA_FILE = System.getProperty("user.home") + File.separator + "primefaces_data.json";
    
    private Map<String, User> userDb = new HashMap<>(); 
    private static List<SharedFile> allFiles = new ArrayList<>();
    private Locale currentLocale;   // To adapte message to the user's language

    private static final String UPLOAD_DIR = System.getProperty("user.home") + File.separator + "fileshare_uploads" + File.separator;

    @Inject
    private Pbkdf2PasswordHash passwordHasher;

    @Inject
    private SecurityContext securityContext;

    @Inject
    private SessionBean sessionBean;

    /**
     * Initialisation phase : Load the data from the disk, creates 1st user if empty DB
     */
    @PostConstruct
    public void init() {
        // Ensure the physical directory exists
        File dir = new File(UPLOAD_DIR);
        if (!dir.exists()) dir.mkdirs();
        loadData();
        // Initial setup if file is empty
        if (userDb.isEmpty()) {
            String password = "admin123";
            String hashedPassword = passwordHasher.generate(password.toCharArray());

            userDb.put("admin", new User("admin", hashedPassword, "ADMIN"));
            saveData();
        }//if

        // Get user's Browser Locale
        currentLocale = FacesContext.getCurrentInstance().getViewRoot().getLocale();
    }

    /**
     * Registers a new user.
     * @param username Unique identifier for the user.
     * @param password The cleartext password provided during registration.
     * @return true if succes, false otherwise
     */
    public boolean register(String username, String password) {
        // Don't mess the DB by registering the same name multiple time
        if (userDb.containsKey(username)) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Registration Failed", "User '" + username + "' is already registered."));
            return false;
        }//if

        String hashedPassword;

        // Generate a salted PBKDF2 hash
        // The salt is embedded in the returned string automatically
        hashedPassword = passwordHasher.generate(password.toCharArray());
        userDb.put(username, new User(username, hashedPassword, "USER"));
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
     * method, which enforces the security policy.</p>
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
     * @return User object if the logged in, null otherwise
    */
    public User authenticate(String username, String password) {
        User user = userDb.get(username);
    
        // 1. Check if user exists
        if (user == null) {
            System.out.println("Login failed: Empty User.");
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Login Failed", "User '" + username + "' does not exist."));
            return null;
        }//if
        
        // 2. Check if password matches
        String stored = user.getPassword();
        if (stored == null) {
            System.err.println("CRITICAL: Password for user [" + username + "] is NULL in memory.");
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Login Failed", "Incorrect password"));
            return null; 
        }//if
        try {
            if (passwordHasher.verify(password.toCharArray(), stored)) {
                System.out.println("User [" + username + "] is logged in.");
                return user;
            }
            System.out.println("Login failed: Incorrect password.");
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Login Failed", "Incorrect password"));
            return null;
        } catch (Exception e) {
            System.out.println("Login failed: Incorrect password.");
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Login Failed", "Incorrect password"));
            return null;
        }
    }    

    /**
     * Handle the uploading of a file by an app user.
     * @param file The file that is being uploaded
     * @param owner Name the user of the app who uploaded this file.
    */
   public void handleUpload(jakarta.servlet.http.Part file, String owner) {
        // Check if the file part is null or if no file was actually selected
        if (file == null || file.getSubmittedFileName() == null || file.getSubmittedFileName().isEmpty()) {
            // FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN, "Upload Error", "Please select a file to upload."));
            addErrorMessage("upload.error.nofile");
            return;
        }//if

        String fileName = file.getSubmittedFileName();
        long fileSize = file.getSize();
        
        // Check if the file size  is valid
        if (fileSize <= 0) {
            // FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Upload Error", "The selected file is empty."));
            addErrorMessage("upload.error.nofile");
            return;
        }//if

        System.out.printf("Uploaded: %s (%d bytes)%n", fileName, fileSize);
        
        // For testing: trigger different error messages based on file
        String extension = getFileExtension(fileName).toLowerCase();
        
        // More localised error: Size error (files over 4KB)
        if (fileSize > 4 * 1024) {
            addErrorMessage("upload.error.size", 
                fileName, 
                String.format("%.2f", fileSize / (1024.0 * 1024.0)),
                "4");
            return;
        }//if
        
        // More localised error: Extension error (non-allowed extensions)
        if ("obj".equals(extension) || "exe".equals(extension) || "bat".equals(extension)) {
            addErrorMessage("upload.error.extension", 
                extension, 
                "PDF, GIF, JPG, PNG");
            return;
        }//if
        
        // More localised error: MIME type error
        String contentType = file.getContentType();
        if (contentType != null && contentType.contains("octet-stream")) {
            addErrorMessage("upload.error.mimetype", contentType);
            return;
        }//if
        
        // More localised error: File signature error (for easy testing with Selenium)
        if (fileName.toLowerCase().endsWith(".fake")) {
            addErrorMessage("upload.error.signature");
            return;
        }//if

        try {
            String token = UUID.randomUUID().toString();
            String originalName = file.getSubmittedFileName();
            
            file.write(UPLOAD_DIR + token);
            
            allFiles.add(new SharedFile(token, originalName, owner));
            saveData();
            
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, "Success", "File uploaded successfully."));
                
        } catch (IOException e) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Server Error", "Could not save the file."));
            // e.printStackTrace();
        }
    }

    /**
     * Handle the uploading of a file by an app user from the PrimeFaces component
     * @param event The Upload event to be handled (contains reference to the file)
    */
    public void handleFileUpload(FileUploadEvent event) {
        // Get the file from the event
        UploadedFile file = event.getFile();
        System.out.println("handleFileUpload()");

        // Check if the file part is null or if no file was actually selected
        if (file == null) {
            addErrorMessage("upload.error.nofile");
            return;
        }//if

        // Process the file (e.g., save to disk or database)
        String originalName = file.getFileName();
        String token = UUID.randomUUID().toString();
        String owner = sessionBean.getUser().getUsername();
        long size = file.getSize();
        
        System.out.println("Uploaded: " + originalName + " (" + size + " bytes) from " + owner);
        
        // Check if the file size  is valid
        if (size <= 0) {
            addErrorMessage("upload.error.nofile");
            return;
        }//if

        // For testing: trigger different error messages based on file
        String extension = getFileExtension(originalName).toLowerCase();
        
        // More localised error: Size error (files over 4KB)
        if (size > 4 * 1024) {
            addErrorMessage("upload.error.size", originalName, String.format("%.2f", size / (1024.0 * 1024.0)), "4");
            return;
        }//if
        
        // More localised error: Extension error (non-allowed extensions)
        if ("obj".equals(extension) || "exe".equals(extension) || "bat".equals(extension)) {
            addErrorMessage("upload.error.extension", extension, "PDF, GIF, JPG, PNG");
            return;
        }//if
        
        // More localised error: MIME type error
        String contentType = file.getContentType();
        if (contentType != null && contentType.contains("octet-stream")) {
            addErrorMessage("upload.error.mimetype", contentType);
            return;
        }//if
        
        // More localised error: File signature error (for easy testing with Selenium)
        if (originalName.toLowerCase().endsWith(".fake")) {
            addErrorMessage("upload.error.signature");
            return;
        }//if

        try {
            java.nio.file.Path path = java.nio.file.Paths.get(UPLOAD_DIR, token);
            
            // Use the inputstream directly to avoid "File Error" from file.write()
            try (java.io.InputStream input = file.getInputStream()) {
                java.nio.file.Files.copy(input, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }

            // Now store with persistence
            allFiles.add(new SharedFile(token, originalName, owner));
            saveData();
            
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(originalName + " saved!"));
        } catch (Exception e) {
            e.printStackTrace(); // This will show the REAL cause in the console
        }          
    }

    /**
     * Streams a file to the client browser.
     * stream only after verifying ownership.
     * @param record The metadata object of the file to be downloaded.
     * @param currentUsername The username of the person requesting the file.
     * @throws SecurityException If the user attempts to download a file they do not own.
     */
    public void download(SharedFile record, String currentUsername) {
        if (record == null) return;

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
     * @return The list of users with their statistics
     */
    public List<UserStats> getUserStatistics() {
        // Check for the 'ADMIN' role
        if (sessionBean.getUser() == null || !"ADMIN".equals(sessionBean.getUser().getRole())) {
        // if (!securityContext.isCallerInRole("ADMIN")) {
            System.out.println("Access denied: No admin role.");
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Security Violation", "Insufficient Privileges."));
            return new ArrayList<>(); // Return empty to protect data
        }//if

        List<UserStats> stats = new ArrayList<>();

        for (String username : userDb.keySet()) {
            System.out.println(">>> "+username);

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
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage("User " + username + " and their files have been deleted."));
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

    /**
     * Get extension of the uploaded file.
     * @param fileName Uploaded file name
    */
    private String getFileExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return (lastDot == -1) ? "" : fileName.substring(lastDot + 1);
    }
    
    /**
     * Get error message from the ressources.
     * @param key Error message Id
     * @param params parameters toi be passed
    */
    private void addErrorMessage(String key, Object... params) {
        ResourceBundle bundle = getResourceBundle();
        String message = bundle.getString(key);
        if (params.length > 0) {
            message = MessageFormat.format(message, params);
        }
        String title = bundle.getString("upload.error.title");
        
        FacesContext.getCurrentInstance().addMessage(null,
            new FacesMessage(FacesMessage.SEVERITY_ERROR, title, message));
    }
    
    /**
     * Get message from the ressources.
     * @param key Message Id
     * @param params parameters toi be passed
    */
    private void addSuccessMessage(String key, Object... params) {
        ResourceBundle bundle = getResourceBundle();
        String message = bundle.getString(key);
        if (params.length > 0) {
            message = MessageFormat.format(message, params);
        }
        String title = bundle.getString("upload.success.title");
        
        FacesContext.getCurrentInstance().addMessage(null,
            new FacesMessage(FacesMessage.SEVERITY_INFO, title, message));
    }
    
    /**
     * Get the message Resource bundle.
    */
    private ResourceBundle getResourceBundle() {
        System.out.println(">>>> getResourceBundle()");
        System.out.println(">>>> Current locale: " + getCurrentLocale());

        FacesContext context = FacesContext.getCurrentInstance();
        Locale locale = getCurrentLocale();
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        
        // Try multiple ways to load the bundle
        try {
            // Method 1: From faces-config
            System.out.println(">>>> Trying method 1: faces-config");
            ResourceBundle bundle = context.getApplication().getResourceBundle(context, "msg");
            System.out.println(">>>> Method 1 SUCCESS");
            return bundle;
        } catch (Exception e1) {
            System.err.println("Failed to load bundle from faces-config: " + e1.getMessage());
            e1.printStackTrace();
            try {
                // Method 2: Direct load
                System.out.println(">>>> Trying method 2: direct load");
                ResourceBundle bundle = ResourceBundle.getBundle("messages", locale);
                System.out.println(">>>> Method 2 SUCCESS");
                return bundle;
            } catch (Exception e2) {
                System.err.println("Failed to load bundle directly: " + e2.getMessage());
                e2.printStackTrace();
                try {
                    // Method 3: With classloader
                    System.out.println(">>>> Trying method 3: with classloader");
                    System.out.println(">>>> ClassLoader: " + cl);
                    ResourceBundle bundle = ResourceBundle.getBundle("messages", locale, cl);
                    System.out.println(">>>> Method 3 SUCCESS");
                    return bundle;
                } catch (Exception e3) {
                    System.err.println("Failed to load bundle with classloader: " + e3.getMessage());
                    e3.printStackTrace();
                    
                    // Try listing what resources are available
                    try {
                        System.err.println(">>>> Attempting to find messages.properties in classpath...");
                        java.net.URL url = cl.getResource("messages.properties");
                        System.err.println(">>>> messages.properties URL: " + url);
                        
                        url = cl.getResource("messages_en.properties");
                        System.err.println(">>>> messages_en.properties URL: " + url);
                    } catch (Exception e4) {
                        System.err.println(">>>> Failed to find resources: " + e4.getMessage());
                    }
                    
                    throw new RuntimeException("Cannot load resource bundle 'messages'", e3);
                }
            }
        }
    }
    
    /**
     * Language switcher methods: english.
    */
    public void switchToEnglish() {
        switchLanguage(Locale.ENGLISH);
    }
    
    /**
     * Language switcher methods: french.
    */
    public void switchToFrench() {
        switchLanguage(Locale.FRENCH);
    }
    
    /**
     * Language switcher methods: german.
    */
    public void switchToGerman() {
        switchLanguage(Locale.GERMAN);
    }
    
    /**
     * Switcher to the local language if indentified
    */
    private void switchLanguage(Locale locale) {
        FacesContext.getCurrentInstance().getViewRoot().setLocale(locale);
        currentLocale = locale;
    }
    
    /**
     * Language switcher methods: czech.
    */
    public void switchToCzech() {
        switchLanguage(new Locale("cs"));
    }

    /**
     * Get the current local language
     * @return Current locale
    */
    public Locale getCurrentLocale() {
        return currentLocale;
    }

    /**
     * Set the current local language
      * @param locale User's locale language
   */
    void setCurrentLocale(Locale locale) {
        this.currentLocale = locale;
    }

}