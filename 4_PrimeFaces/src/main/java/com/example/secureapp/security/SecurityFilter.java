package com.example.secureapp.security;

import com.example.secureapp.beans.SessionBean;
import jakarta.inject.Inject;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * <p>Border Controller for the FileShare application.</p>
 * * <p>This filter implements the <b>Policy Enforcement Point (PEP)</b> pattern.
 * It intercepts requests to sensitive JSF views to prevent <b>Forced Browsing</b> 
 * and <b>Privilege Escalation</b>.</p>
 * @author Alexian Plancke / FIT Brno
 */
@WebFilter(urlPatterns = {"/dashboard.xhtml", "/details.xhtml", "/admin.xhtml"})
public class SecurityFilter implements Filter {

    @Inject
    private SessionBean sessionBean;

    /**
     * Intercepts the request to verify the user's authentication state and role.
     * * @param request  The incoming ServletRequest
     * @param response The outgoing ServletResponse
     * @param chain    The filter chain to proceed if authorized
     * @throws IOException      If a redirect or error cannot be written
     * @throws ServletException If the filter processing fails
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String path = req.getServletPath();
        String uri = req.getRequestURI();

        System.out.println("doFilter [" + path + ", " + uri + "]");

        // Authorization Check: Role-based access control for administrative views
        // This prevents Privilege Escalation where a standard user guesses the admin URL
        /*
        if (path.contains("admin.xhtml") && !"admin".equals(sessionBean.getUsername())) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Access Denied: Admin Rights Required");
            return;
        }//if */
        // Check if the user is accessing an admin resource (clean or physical)
        if (uri.contains("/admin")) {
            if (sessionBean.getUser() == null || !"ADMIN".equals(sessionBean.getUser().getRole())) {
                System.out.println("HttpServletResponse.SC_FORBIDDEN");
                // res.sendError(HttpServletResponse.SC_FORBIDDEN, "Administrative access required.");
                res.sendRedirect(req.getContextPath() + "/dashboard");
                return;
            }//if
            System.out.println("SecurityFilter: grant access to admin restricted ressources.");
        }//if

        // ALLOW standard static resources (CSS, JS, PrimeFaces resources, login page)
        boolean isLoginPage = path.contains("index") || path.contains("login") || path.contains("register");
        boolean isResource = path.contains("jakarta.faces.resource");
        if (isLoginPage || isResource || (sessionBean != null && sessionBean.isLoggedIn())) {
            System.out.println("SecurityFilter: grant access to unauthenticated ressources.");
            chain.doFilter(request, response);
            return;
        }//if

        // Authentication Check: Ensure a session exists with a valid username
        if (sessionBean == null || sessionBean.getUser() == null) {
            System.out.println("SecurityFilter: No active session => sendRedirect to /login.");
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }//if

        // System.out.println("chain.doFilter [,]");
        chain.doFilter(request, response);
    }
}