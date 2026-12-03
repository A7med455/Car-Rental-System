package com.carrental.system.config;

import com.carrental.system.model.Person;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

// Blocks a page unless the logged-in user (stored in the session) has the right role
public class RoleInterceptor implements HandlerInterceptor {

    private final String role;

    public RoleInterceptor(String role) {
        this.role = role;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Person user = (Person) request.getSession().getAttribute("user");
        if (user == null || !role.equals(user.getRole())) {
            response.sendRedirect("/login");
            return false;
        }
        return true;
    }
}
