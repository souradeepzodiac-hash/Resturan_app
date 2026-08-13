package com.restaurant.security;

public enum AppModule {
    DASHBOARD("Dashboard"),
    POS("Point of Sale"),
    ORDERS("Orders"),
    TABLES("Tables"),
    MENU("Menu"),
    INVENTORY("Inventory"),
    CUSTOMERS("Customers"),
    EMPLOYEES("Employees"),
    REPORTS("Reports"),
    SETTINGS("Settings"),
    USERS("User Management"),
    KITCHEN("Kitchen"),
    BACKUP("Backup");

    private final String title;

    AppModule(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
