package com.example.secureapp.beans;

import com.example.secureapp.model.User;
import com.example.secureapp.beans.FileBean;
import com.example.secureapp.model.SharedFile;
import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;
import jakarta.inject.Inject;
import jakarta.faces.application.FacesMessage;
import com.ocpsoft.pretty.faces.config.PrettyConfig;
import com.ocpsoft.pretty.faces.config.mapping.UrlMapping;
import jakarta.faces.context.FacesContext; 
import java.io.Serializable; 
import org.primefaces.PrimeFaces;


/**
 * <p>Manages the state and authentication lifecycle for an individual user session.</p>
 * * <p>In the JSF architecture, this bean serves as the primary controller for 
 * identity-related actions. It maintains the {@code username} of the currently 
 * authenticated user, which is utilized by the {@code SecurityFilter} for 
 * authorization checks.</p>
 * * <p><b>Security Note:</b> This bean implements {@link Serializable} to support 
 * session passivation/replication, which is a requirement for Jakarta EE 
 * high-availability environments.</p>
 * * @author Alexian Plancke / FIT Brno
 */
@Named
@SessionScoped
public class SessionBean implements Serializable {
    /** * Reference to the application-scoped data service. 
     */    
    @Inject
    private FileBean fileBean; // Injecting the "Database" bean

    /** Transient field for the username provided in the login/registration form. */
    private String inputUser;
    /** Transient field for the user who is currently logged in. */
    private User user;
    /** * Transient field for the raw password provided in forms. 
     * <p><b>Security Note:</b> This value should never be persisted to the 
     * application state beyond the scope of the authentication request.</p>
     */    
    private String inputPass;
    /** Capability token for specific file downloads. */
    private String tempDownloadId;
    /** File part for handling multipart/form-data uploads. */
    private jakarta.servlet.http.Part uploadedFile;

    // Fields for application state
    /** The identity of the currently logged-in user. If null, the user is anonymous. */
    private String username;
    /** The file currently being inspected in the details view. */
    private SharedFile selectedFile;

    private String lastErrorMessage;

    /**
     * Default constructor.
     */
    public SessionBean() {}

    /**
     * Attempts to authenticate the user against the {@code FileBean} records.
     * @return A navigation string to the dashboard on success, or {@code null} 
     * to reload the current page on failure.
     */
    public String login() {
        this.user = fileBean.authenticate(inputUser, inputPass);
        if (this.user != null) {
            // Navigation by Pretty ID replaces the page address
            this.username = inputUser;
            return "pretty:dashboard"; 
            // return "dashboard?faces-redirect=true";
        }//if

        // If validation fails, messages are already added to FacesContext
        return null; // Stay on index to show error messages
    }

    /**
     * Terminates the user session and clears all identity state.
     * @return Redirect to the index page.
     */
    public String logout() {
        this.user = null;
        this.username = null;
        this.inputUser = null;
        this.inputPass = null;
        // Old way: return "index?faces-redirect=true";
        return "pretty:index";
    }

    // Getters and Setters (JSF requires these for 'property' access)
    public String getInputUser() { return inputUser; }
    public void setInputUser(String inputUser) { this.inputUser = inputUser; }
    public String getInputPass() { return inputPass; }
    public void setInputPass(String inputPass) { this.inputPass = inputPass; }
    public String getTempDownloadId() { return tempDownloadId; }
    public void setTempDownloadId(String tempDownloadId) { this.tempDownloadId = tempDownloadId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public SharedFile getSelectedFile() { return selectedFile; }
    public void setSelectedFile(SharedFile selectedFile) { this.selectedFile = selectedFile; }
    public User getUser() { return user; }
    public jakarta.servlet.http.Part getUploadedFile() { return uploadedFile; }
    public void setUploadedFile(jakarta.servlet.http.Part uploadedFile) { this.uploadedFile = uploadedFile; }
    public String getLastErrorMessage() { 
        System.err.println("lastErrorMessage: " + lastErrorMessage);
        return lastErrorMessage; 
    }
    
    /**
     * Programmatic check to determine if the session is authenticated.
     * Used by JSF pages to toggle UI visibility (rendered attributes).
     * @return true if an identity is associated with this session.
     */
    public boolean isLoggedIn() { return user != null; }

    /**
     * Sets the context for the detailed file view.
     * @param file The file resource to inspect.
     * @return Navigation string to details view.
     */
    public String viewDetails(SharedFile file) {
        this.selectedFile = file;
        // Redirects to details.xhtml
        // return "details?faces-redirect=true";
        return "pretty:details";
    }

    /**
     * Handles the registration of a new user identity.
     * <p>Triggers the PBKDF2 hashing process within the {@code FileBean}.</p>
     * @return null to stay on the current page and display status messages.
     */
    public String register() {
        // Basic validation
        if (inputUser == null || inputUser.length() < 3) {
            // Message the error :
            // FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Registration Failed", "Username too short.")); 
            // Update the dialog content and show it :
            this.lastErrorMessage = "Registration Failed: Username is too short!";
            PrimeFaces.current().ajax().update(":errorDetail");
            PrimeFaces.current().executeScript("PF('errorDlg').show();");
            return null;
        }
        
        if (fileBean.register(inputUser, inputPass)) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, "Success", "Account created! You can now login."));
        }
        return null; // <== Stay on register page to allow them to try again
    }

}