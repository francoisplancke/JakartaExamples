package com.example.secureapp.security;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.security.enterprise.identitystore.DatabaseIdentityStoreDefinition;
import jakarta.annotation.security.DeclareRoles;

/**
 * <p>Central Security Configuration.</p>
 * <p>Login page routing is handled via web.xml.</p>
 */
@DatabaseIdentityStoreDefinition(
    dataSourceLookup = "java:comp/DefaultDataSource",
    callerQuery = "select password from users where username = ?",
    groupsQuery = "select role from users where username = ?"
)
@DeclareRoles({"ADMIN", "USER"})
@ApplicationScoped
public class SecurityConfig {
    // Acts as the trigger for the Jakarta Security subsystem
}