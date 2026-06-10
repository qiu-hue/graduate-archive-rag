package com.example.archive.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;

public class SecurityUtils {

    public static Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    public static Long getCurrentUserId() {
        Authentication auth = getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long)) return null;
        return (Long) auth.getPrincipal();
    }

    public static String getCurrentRole() {
        Authentication auth = getAuthentication();
        if (auth == null || auth.getAuthorities().isEmpty()) return null;
        return auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
    }

    @SuppressWarnings("unchecked")
    public static String getCurrentCollege() {
        Authentication auth = getAuthentication();
        if (auth == null || auth.getDetails() == null) return "";
        if (auth.getDetails() instanceof Map) {
            return (String) ((Map<String, Object>) auth.getDetails()).getOrDefault("college", "");
        }
        return "";
    }

    @SuppressWarnings("unchecked")
    public static Long getCurrentStudentId() {
        Authentication auth = getAuthentication();
        if (auth == null || auth.getDetails() == null) return 0L;
        if (auth.getDetails() instanceof Map) {
            Object val = ((Map<String, Object>) auth.getDetails()).get("studentId");
            if (val instanceof Integer) return ((Integer) val).longValue();
            if (val instanceof Long) return (Long) val;
        }
        return 0L;
    }

    public static boolean isCurrentRole(String role) {
        return role.equals(getCurrentRole());
    }
}
