package com.restaurant.security;

import com.restaurant.models.UserAccount;

/**
 * In-memory session for the currently signed-in employee.
 */
public final class SessionContext {
    public static final long IDLE_TIMEOUT_MS = 15 * 60 * 1000L;
    private static volatile UserAccount currentUser;
    private static volatile long lastActivityMillis;

    private SessionContext() {
    }

    public static void login(UserAccount user) {
        if (user != null) {
            user.setPasswordHash(null);
        }
        currentUser = user;
        touch();
    }

    public static void logout() {
        currentUser = null;
        lastActivityMillis = 0;
    }

    public static void touch() {
        lastActivityMillis = System.currentTimeMillis();
    }

    public static boolean isIdleTimedOut() {
        return isLoggedIn() && lastActivityMillis > 0
                && System.currentTimeMillis() - lastActivityMillis > IDLE_TIMEOUT_MS;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static UserAccount getCurrentUser() {
        return currentUser;
    }

    public static int getUserId() {
        return currentUser == null ? 0 : currentUser.getUserId();
    }

    public static int getEmployeeId() {
        return currentUser == null ? 0 : currentUser.getEmployeeId();
    }

    public static String getDisplayName() {
        if (currentUser == null) {
            return "";
        }
        if (currentUser.getEmployeeName() != null && !currentUser.getEmployeeName().isBlank()) {
            return currentUser.getEmployeeName();
        }
        return currentUser.getUsername();
    }

    public static UserRole getRole() {
        if (currentUser == null || currentUser.getRole() == null) {
            throw new SecurityException("No signed-in user.");
        }
        return currentUser.getRole();
    }

    public static boolean canAccess(AppModule module) {
        return isLoggedIn() && getRole().canAccess(module);
    }

    public static void require(AppModule module) {
        if (!canAccess(module)) {
            throw new SecurityException("Your role cannot access " + module.getTitle());
        }
    }
}
