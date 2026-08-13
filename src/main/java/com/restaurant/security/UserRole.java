package com.restaurant.security;

/**
 * Application roles and the modules each role may open.
 */
public enum UserRole {
    ADMINISTRATOR,
    MANAGER,
    CASHIER;

    public static UserRole fromName(String name) {
        if (name == null) {
            return CASHIER;
        }
        try {
            return UserRole.valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return CASHIER;
        }
    }

    public boolean canAccess(AppModule module) {
        return switch (this) {
            case ADMINISTRATOR -> true;
            case MANAGER -> module != AppModule.EMPLOYEES
                    && module != AppModule.USERS
                    && module != AppModule.SETTINGS
                    && module != AppModule.BACKUP;
            case CASHIER -> module == AppModule.POS
                    || module == AppModule.ORDERS
                    || module == AppModule.TABLES
                    || module == AppModule.CUSTOMERS
                    || module == AppModule.KITCHEN
                    || module == AppModule.REPORTS;
        };
    }

    public boolean isAdmin() {
        return this == ADMINISTRATOR;
    }

    public boolean canManageMenu() {
        return this == ADMINISTRATOR || this == MANAGER;
    }

    public boolean canViewFullReports() {
        return this != CASHIER;
    }

    public String displayName() {
        return switch (this) {
            case ADMINISTRATOR -> "Administrator";
            case MANAGER -> "Manager";
            case CASHIER -> "Cashier";
        };
    }
}
