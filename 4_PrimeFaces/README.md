# PrimeFaces with PrettyFaces 

Let's start from the same simple file exchange application which is now a bit more secure and put it to another level of refinement with the help of PrettyFaces (for clean URLs) and PrimeFaces (for advanced UI components).
PrettyFaces makes possible to map a URL like /dashboard.xhtml to /dashboard, which is not only more elegant but also great for security as it perfectly fit the Security through Obscurity (see https://en.wikipedia.org/wiki/Security_through_obscurity).
In a second phase, we are addressing another issue: our file exchange app example is functional, but it's ugly and doesn't take much care of the User eXperience. PrimeFaces is an open-source User Interface component library for JavaServer Faces-based applications, which perfectly fit our goal to get it better looking and more useable.

## Map URLS with PrettyFaces
The first step is to create the pretty-config.xml in /src/main/webapp/WEB-INF
A mapping is declared for every page in the application, with an ID, the xhtml page and how it should be rewritten.

Since PrettyFaces intercepts the request, our SecurityFilter needs to be updated to check the mapped URL instead of reacting to "admin.xhtml". Also, if a user tries to bypass the clean URL by typing admin.xhtml directly, we should decide whether to allow it or force a redirect to the clean /admin.

The JSF navigation strings should also use the newly defined Pretty Mapping IDs. This is done by updating the navigation in SessionBean.java. 
As an example, `return "pretty:login";` replaces `return "index?faces-redirect=true";`

Really important: Add the new dependancies to POM.xml (including but not limited to rewrite-config-prettyfaces, rewrite-integration-faces, rewrite-servlet), because PrettyFace is FAILLING SILENTLY.

Also, think to update the web.xml configuration file to include the "pretty filter" and the "security filter", to chain those filters. Otherwise, pretty is ignoring your security configuration for the rewritten URLs, instead of "chaining the Forwards".

## A better UX with PrimeFaces
Add the PrimeFaces dependencies in the POM.xml.
Select your primefaces.THEME in the web.xml (saga is the default, bootstrap is more facebook style) and Add the <multipart-config> to your <servlet> configuration.

Now, let's add a navigation bar. The way chosen is to put it as a template, which is no web page but a snippet that is meant to by activated in all the pages. This adds consistency, save efforts and ease the maintenance of the pages. Create "template.xhtml" in WEB-INF and use it in your page by adding `template="/WEB-INF/template.xhtml"` to your composition. 
The navigation bar manages the login, logout which can therefore be removed from the pages. From a UX point of view, it is always at the same place for any page, plus it saves space for the features. The bar is dynamic, meaning that it adapts to the context: if you are logged in as user, logged in as admin (`rendered="#{sessionBean.loggedIn and sessionBean.user.role eq 'ADMIN'}"`) or logged out(`rendered="#{not sessionBean.loggedIn}"`), the available options are proposed accordingly. PrimeFaces also includes icons that are giving a visual reference to the user like `icon="pi pi-home"` for Home, and also giving a more friendly look & feel. All the pages have to be formatted this way, and all the now unnecessary linking removed, resulting in a clearer code and a better UX. 

Now, it is super easy to Split Login and Register. This brings more clarity and prepare a more serious Register form, with additional data like email. Just, do not forget to add the new Register page to the list of pages that can be accessed without being connected.

More complicated, leverage PrimeFaces capacities for a better Upload UX. The control that upload the file can be changed for a better one p:fileUploadAdd in "dashboard.xhtml". A new handleFileUpload() is added in the FileBean to manage correctly the way the data is saved without causing an exception. Do not forget to update=":listContainer": This pushes the new data to the browser without a full page refresh (using the AJAX Push-Pull mechanism). Also the table really looks prehistoric (WWW speaking of course), let's move it to a modern look and feel. Here you replace the `h:dataTable` by a `p:dataTable id="fileTable"`. There are some interresting features like "emptyMessage" property, that replaces an useless empty table by an informative message. 

The messages as they stand are really bad UX: they appear at a static place without relation to the event and don't really look like messages, just lines on the page, hard to be identified as application feedback to the user. But in PrimeFaces, replacing a static list of messages with "Toast" notifications is fairly easy. Just replace the `<h:messages>` by `<p:growl id="growl" showDetail="true" sticky="false" life="3000" />` which as you can see provide many useful controls. 
For errors, a persistent message is more appropriate. In this case, you can replace ypur `<h:messages>` by `<p:messages id="messages" showDetail="true" closable="true"> <p:autoUpdate /> </p:messages>`. The best part is that your Java code remains exactly the same: both components listen for the standard FacesContext messages. And you can have both coexisting by using the severity attribute. This allows you to "filter" which messages go to the floating popup and which ones stay in the inline alert box. But applied to register.xhtml, we can see that there's still a problem: When the page reloads completely, the FacesContext is cleared. Again, the solution lays in End-to-End PrimeFaces components: Switch to <p:commandButton>. This uses AJAX to send the data, meaning the page stays alive and the p:growl or p:messages can "catch" the message and display it.
For error message, a modal window poping up would be even better. Good news, it's also in the toolkit: Add the `<p:dialog ...>`, create a new property lastErrorMessage in sessionBean, and trigger the display of the box with `PrimeFaces.current().ajax().update(":errorDetail"); PrimeFaces.current().executeScript("PF('errorDlg').show();");`. No way the user would miss the message now.

Our admin page also need some refurbishing, let's change the tab, add icons, and set proper message handling.

It would also be nice to show the localisation of upload error messages. We already have <p:growl> or <p:messages> in our page. Let's change <p:fileUpload ..>  
Sweet spot: Adding a test control to select the Locale (easier) to Test Localization.
Also implement a sizeLimit to something ridiculously low to test it easily. 
Added messages_XX.properties in resources and configured in faces-config.xml (look for <locale-config>).
Most of the work lays in fileFBean, Locale has been added to the Class + getLocale, look at some tool methods like getResourceBundle() to download the messages for each Locale, and in handleFileUpload() added filter on size + error message, filter on extension + error message, etc.. Also changed previously existing error message to get messages in the localised resources.
To demonstrate, just upload a file with wrong extension (no image and no pdf allowed) or which is > 4KB.

### Want to practice?
1. The detail page is still old style (except for the navigation bar): apply your learnings to make it consistent with the rest of the app.
2. Add modal to the login page instead of messages.

### Project Architecture (Directory Structure)
This structure follows the Standard Maven Layout. Note that webapp/WEB-INF is critical for JSF as it holds the configuration files that the container looks for upon deployment.

primeface-demo/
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
        │   ├── messages.properties          (fallback/default)
        │   ├── messages_cs.properties       (Czech)
        │   ├── messages_en.properties       (English)
        │   ├── messages_fr.properties       (French)
        │   ├── messages_de.properties       (German)
        │   └── META-INF/
        │       └── beans.xml               # Enables CDI (Contexts and Dependency Injection) trigger 
        │                                   # allows WildFly to "inject" the FileBean into the SessionBean
        └── webapp/
            ├── WEB-INF/
            │   ├── faces-config.xml        # JSF Configuration
            │   ├── pretty-config.xml       # PrettyFaces config file
            │   ├── template.xml            # Navigation menu template
            │   └── web.xml                 # Configure FacesServlet, pretty filter & security filter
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

1.  **Build the WAR file:**

    ```bash
    mvn clean install 
    ```
   
    This will generate `primefaces-demo.war` in the `target/` directory.

3.  **Deploy:**
    * **GlassFish/Payara:** Copy the `.war` to the `autodeploy/` folder or use the Admin Console (port 4848).
    * **WildFly:** Copy the `.war` to `standalone/deployments/` (NB: That's the one we used for our tests)

4.  **Access the App:**
    Open your browser to: `http://localhost:8080/primefaces-demo/`

5.  **Build the Javadoc:**
    ```bash
    mvn javadoc:javadoc
    ```

    This will generate the javadoc in the `target/reports/apidocs` directory.

## Point of interrest
This example is very visual, and one approach is to compare, page by page, how the application looks BEFORE and how the application looks after refurbishing with PrimeFaces. It's shoking how improved is the User eXperience.