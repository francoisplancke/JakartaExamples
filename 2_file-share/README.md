# JSF security options besides Spring security 

This is a simple file exchange application with different access levels: 
- unregistered user can download a file with a token
- registered user can updoad a file, share downloaded files, download shared files
- administrator can also delete users
But our goal here isn't to demonstrate how to build a Jakarta EE 10 application with JSF (Jakarta Faces), but to highlight the importance of securing it. To demonstrate the anatomy of common web vulnerabilities, we will deploy an intentionally "Unsafe" version of this app to explore how missing security layers lead to data breaches, then systematically apply the framework’s built-in tools (Filters, JAAS, and Hashing) to transform it into a more "Secured" version.

## Security Flaws (Teaching Points)
* Broken Access Control : Currently, anyone can bypass the login page by typing /dashboard.xhtml or /admin.xhtml (yes, even this one!) directly into the address bar.
The Fix (Option: Jakarta Servlet Filter): We will implement a Filter that intercepts every request. It checks if the SessionBean has a valid user; if not, it triggers a server-side redirect before the JSF page even begins to render.

* Insecure Direct Object Reference (IDOR) : if a user changes the File ID in the details.xhtml URL, the server streams the file without checking if the current user actually owns it.
The Fix (Option: JSF Component Logic / Method Security): We will add an authorization check inside the FileBean.download() method that compares the SessionBean.username against the SharedFile.ownerName.

* Cleartext Credentials : unsafe mode stores passwords as plain text. Anyone with access to the server's disk can steal all user accounts (including admin).
The Fix (Option: Jakarta Security / PBKDF2 Password Hashing): Instead of saving the raw string, we will use the Pbkdf2PasswordHash interface (part of Jakarta Security) to generate a "salted hash" before saving it to JSON.

* Privilege Escalation : A regular user can access the admin.xhtml page. Even if the link is hidden, the page is functional for anyone who knows the URL.
The Fix (Option: Jakarta EE Caller Roles): We will use @DeclareRoles({"ADMIN", "USER"}) and the SecurityContext to check if a user has the "ADMIN" role before allowing the admin.xhtml logic to execute.

### Project Architecture (Directory Structure)
This structure follows the Standard Maven Layout. Note that webapp/WEB-INF is critical for JSF as it holds the configuration files that the container looks for upon deployment.

jsf-security-demo/
├── pom.xml                                 # Project dependencies and build config
│   README.md                               # The file you are currently carefully reading
└── src/
    └── main/
        ├── java/
        │   └── com/example/secureapp/
        │       ├── beans/
        │       │   ├── FileBean.java       # Core Logic & State for files
        │       │   └── SessionBean.java    # Core Logic & State for users & sessions
        │       ├── model/
        │       │   ├── User.java           # Model for users
        │       │   └── SharedFile.java     # Model for file data
        │       └── security/
        │           ├── SecurityConfig.java # Central Security Configuration
        │           └── SecurityFilter.java # Implement Policy Enforcement Point (PEP)
        ├── resources/
        │   └── META-INF/
        │       └── beans.xml               # Enables CDI (Contexts and Dependency Injection) trigger 
        │                                   # allows WildFly to "inject" the FileBean into the SessionBean
        └── webapp/
            ├── WEB-INF/
            │   ├── web.xml                 # Defines the FacesServlet
            │   └── faces-config.xml        # JSF Configuration
            ├── admin.xhtml                 # Simplest administrator interface: list and delete users
            ├── details.xhtml               # Display a file's metadata, share and download trigger
            ├── dashboard.xhtml             # Connected user’s private workspace: List of owned/shared files and provides the multi-part form for file uploads
            ├── index.xhtml                 # Allows anonymous downloads via ID and provides the primary entry point to the authentication flow
            └── login.xhtml                 # Allows both authentication and registration (for UI simplicity)


## Prerequisites
* Java 17+
* Maven 3.8+
* Jakarta EE 10 Compatible Server (e.g., GlassFish 7, Payara 6, or WildFly 27+)

## How to Build and Run

1.  **Build the UNSAFE WAR file:**

    ```bash
    mvn clean install -Punsafe
    ```
    
    **Build the SECURE WAR file:**
    ```bash
    mvn clean install -Psecure
    ```
    
    This will generate `jsf-security-demo.war` in the `target/` directory.

3.  **Deploy:**
    * **GlassFish/Payara:** Copy the `.war` to the `autodeploy/` folder or use the Admin Console (port 4848).
    * **WildFly:** Copy the `.war` to `standalone/deployments/` (NB: That's the one we used for our tests)

4.  **Access the App:**
    Open your browser to: `http://localhost:8080/jsf-security-demo/`

5.  **Build the Javadoc:**
    ```bash
    mvn javadoc:javadoc
    ```

    This will generate the javadoc in the `target/reports/apidocs` directory.

## Point of interrest
1. Creation of 2 profile: Configured pom.xml with <profiles> for unsafe and secure.
2. Privilege Escalation Mitigation (RBAC) was fixed by Injecting SecurityContext into the backend.
   a programmatic check was added to getUserStatistics() in FileBean.java with securityContext.isCallerInRole("ADMIN")
3. Insecure Direct Object Reference (IDOR) & Horizontal Escalation was addressed to ensure users can only see their own 
   files or files shared specifically with them. Changes are located in both model SharedFile.java to add ownerName and 
   a sharedWith (the Access Control List), and to FileBean.java to filter results based on the sessionBean.getUsername().
4. Protection Against Cleartext Credentials: Pbkdf2PasswordHash has been Injected into FileBean.java.
   Upward compatibility is necessary to demo both Unsafe and Secure => Implemented a Discriminator Prefix ("U" vs "S").
5. Authentication & Identity Storage: The hardcoded logic was moved to a formal Jakarta Security Identity Store.
   This tells WildFly how to find users (via the DatabaseIdentityStoreDefinition) and declares the formal roles 
   (ADMIN, USER) available in the system. A new file was created: SecurityConfig.java
6. On top of this, we addressed the ViewExpiredException and data persistence crashes. In web.xml, we sSwitched to client
   state saving for demo stability. This isn't only a UX improvement, it avoid giving technical details an attacker could
   leverage.

Switching from Unsafe to Secure is easy and can be used to show the application behaviour gaps, like:
- directily access to the admin panel in Unsafe and delete a user (Gosh). Try the same in Secure
- create a user in Unsafe and then create a user in safe mode. Open the json to show how password is secured
