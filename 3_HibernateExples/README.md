Here's our path to hibernate: let's add some persistence to our file sharing application, step by step.

First, you need a database (MySQL here) and to configure access in persistence.xml. VERY IMPORTANTLY, create de database and setup your user/password in \src\main\resources\META-INF\persistence.xml. Alternatively, just run hibernate_demo.sql as root to create a database and a user for the examples.

## Example001
Now let's start with User sharing files with other users.
We create the User.java and UserGroup.java in src/main/java/com/example/secureapp/model/, to import jakarta.persistence.* and to add @Entity and @Table(name = "file_shares") instructions to the public class FileShare to guide Hibernate. The @Id annotation is inherited from javax.persistence.Id, indicating the member field below is the primary key of current entity. The @GeneratedValue annotation is to configure the way of increment of the specified column(field), i.e. in Mysql, you may specify auto_increment in the definition of table to make it self-incremental.
In the User model we add @Entity and @Table(name = "file_shares"), import FileShare and its set&get, a unique id for DB key, @Id & @GeneratedValue(same as for FileShare), and the relation with both File and User are @ManyToOne(cascade = CascadeType.PERSIST).
Now, let's use those object in our Example0001. You need to manage your relation with the database with 2 instances:
* EntityManagerFactory (EMF): This is a heavy, thread-safe object that represents the database configuration. Its primary job is to establish the connection pool and map your Java classes to MySQL tables. You typically create one EMF for the entire lifetime of your application.
* EntityManager (EM): This is a lightweight "short-lived" object used to perform actual database operations (like persist, find, or merge). It manages the Persistence Context, acting as a 1st-level cache that tracks changes to your objects. You create a new EM for every transaction or user request and close it immediately afterward.
The steps are:
Create 2 users
Create 1 file owned by user1
Share this file with user2
Persist and see look at the DB content.

NB: In Example001.java, we also add some functions to Clean the DB (for reproductability), Create a User, a File, and to share a file with another User.
But we we run, something unexpected happens, extra users are created:
--- DATABASE CONTENT: Files ---
File: report.pdf | Owner: Bob | Owner DB ID: 12
--- DATABASE CONTENT: Users ---
Id: 10 | User: Bob | Pass: pass123 | Role: USER
Id: 11 | User: Alice | Pass: pass123 | Role: USER
Id: 12 | User: Bob | Pass: null | Role: USER
Id: 13 | User: Alice | Pass: null | Role: USER

Those unexpected duplicates illustrate a golden rule with  Hibernate: "No ID => New Row". To fix this critical bug, we can either pass the existing object Bob and Alice because they would contain the Id once created in DB. A support function that retreive their data from the name including their Id would be really useful.

What we have seen:
- How to persist a reccord
- The @ManyToOne: a User owns many files
- The @ManyToMany: a User shares many files and has many shared files

## Example002
First, let's fix the duplication bug introduced in Example001. Instead of passing the name, just pass the Object containing the unique Id of the reccord. That's it.
Another important point to understand is Managed vs Non-managed. Run the example and verify that password is not saved when detached, and saved when merged.

What we have seen:
- Managed when created
- How to detach (non-managed state)
- How to manage again with merge

## Example003
This example shows how to create 2 different transactions. The persistence context is lost when the transaction is closed, nevertheway, the Id is still set in the object, and it permit Hibernate to identify what's to be created and what already exusts in the database.
In this example, we retrieve Alice & Bob from the database, from their name (could be problematic if name isn't unique). Then Bob upload a file, share to Alice, persist and close the the transaction. In the second transaction, Alice modify the file, which result in having the LastModifiedBy to by changed. Could have been problematic, but not: Hibernate relies on both persitence context and Id to decide when a to create, even on cascade.

## Example004
Synchronising your Object instances with the database is tricky. You may think therefore that the DB must have the lead => the database Id is THE identifier. 
Sound reasonable, so let's implement that 2 instances is equal if their Id are the same and add this to our User class:
@Override
public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof User)) return false;
    User user = (User) o;
    return java.util.Objects.equals(id, user.id);
}

@Override
public int hashCode() {
    // Both return 0 if id is null, forcing a collision in the Set
    return java.util.Objects.hashCode(id);
}

Now, you want to batch create users, so you instanciate them and add them to a hash set, then scan the set to persit them. But only the first one has been created.
Lest's investigate:
1. Donald and Nicolás are created in Java. Both have id = null.
2. You add Donald. The HashSet calculates hashCode(null) which is 0.
3. You add Nicolás. The HashSet calculates hashCode(null) which is again 0.
4. Since the hashcodes match, Java calls Nicolás.equals(Donald). With the new code, Objects.equals(null, null) returns true.
5. The HashSet assumes Nicolás is a duplicate of Donald and ignores him.
In the en, you set only contains one user to be persisted.
This example highlight that you can't rely on the Id before an instance has been persisted, even if batch creations can be very effective in term of performance.

### Project Architecture (Directory Structure)
This structure follows the Standard Maven Layout. Note that webapp/WEB-INF is critical for JSF as it holds the configuration files that the container looks for upon deployment.

HibernateExples/
Project_Root/
├── pom.xml                                 # Project dependencies and build config
├── README.md                               # The file you are currently carefully reading
├── hibernate_demo.sql                      # SQL queries to create a database for the demo
└── src/
    └── main/
        ├── java/
        │   └── com/example/hibernate/ 
        │       ├── beans/
        │       ├── model/
        │       │   ├── User.java           # Model for users
        │       │   ├── FileShare.java      # Model for relation of sharing a File to a user
        │       │   └── File.java           # Model for file data
        │       ├── Example01.java          # Caracterise a case that create duplicates without noticing
        │       ├── Example02.java          # Fix the Duplication Bug, then demonstrate Managed VS Non-Managed
        │       ├── Example03.java          # Expand our model with Created by, use several transactions
        │       └── Example03.java          # Danger on relying on the Id is a unique identifier
        └── resources/
            └── META-INF/           
                └── persistence.xml  



## Prerequisites
* Java 17+
* Maven 3.8+
* Mysql

## How to Build and Run

1.  **Build and run the different examples:**
 mvn clean compile exec:java "-Dexec.mainClass=com.example.hibernate.Example001"
 mvn clean compile exec:java "-Dexec.mainClass=com.example.hibernate.Example002"
 mvn clean compile exec:java "-Dexec.mainClass=com.example.hibernate.Example003"
 mvn clean compile exec:java "-Dexec.mainClass=com.example.hibernate.Example004"

**Build the Javadoc:**
    ```bash
    mvn javadoc:javadoc
    ```
    This will generate the javadoc in the `target/reports/apidocs` directory.
