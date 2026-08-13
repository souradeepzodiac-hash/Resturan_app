package com.restaurant.database;

import com.restaurant.utils.AppLogger;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates the normalized Access schema on first launch.
 */
public final class SchemaInitializer {
    private SchemaInitializer() {
    }

    public static void ensureSchemaSafe() {
        try {
            ensureSchema(DatabaseManager.getConnection());
        } catch (SQLException e) {
            throw DatabaseManager.translate(e);
        }
    }

    public static void ensureSchema(Connection connection) throws SQLException {
        createTable(connection, "Roles", """
                CREATE TABLE Roles (
                    RoleID COUNTER PRIMARY KEY,
                    RoleName VARCHAR(40) NOT NULL,
                    Description VARCHAR(255)
                )
                """);

        createTable(connection, "Employees", """
                CREATE TABLE Employees (
                    EmployeeID COUNTER PRIMARY KEY,
                    FullName VARCHAR(120) NOT NULL,
                    Phone VARCHAR(30),
                    Email VARCHAR(120),
                    PositionTitle VARCHAR(80),
                    EmployeeStatus VARCHAR(20) NOT NULL,
                    DateJoined DATETIME
                )
                """);

        createTable(connection, "Users", """
                CREATE TABLE Users (
                    UserID COUNTER PRIMARY KEY,
                    Username VARCHAR(50) NOT NULL,
                    PasswordHash VARCHAR(255) NOT NULL,
                    RoleID LONG NOT NULL,
                    EmployeeID LONG,
                    IsActive YESNO,
                    MustChangePassword YESNO,
                    LastLogin DATETIME,
                    CreatedAt DATETIME
                )
                """);

        createTable(connection, "MenuCategories", """
                CREATE TABLE MenuCategories (
                    CategoryID COUNTER PRIMARY KEY,
                    CategoryName VARCHAR(80) NOT NULL,
                    DisplayOrder LONG,
                    IsActive YESNO
                )
                """);

        createTable(connection, "MenuItems", """
                CREATE TABLE MenuItems (
                    ItemID COUNTER PRIMARY KEY,
                    ItemCode VARCHAR(30) NOT NULL,
                    ItemName VARCHAR(120) NOT NULL,
                    CategoryID LONG NOT NULL,
                    Description MEMO,
                    Price DOUBLE NOT NULL,
                    CostPrice DOUBLE,
                    IsAvailable YESNO,
                    PrepTimeMinutes LONG,
                    TaxCategory VARCHAR(40),
                    IsActive YESNO
                )
                """);

        createTable(connection, "DiningTables", """
                CREATE TABLE DiningTables (
                    TableID COUNTER PRIMARY KEY,
                    TableNumber VARCHAR(20) NOT NULL,
                    Capacity LONG,
                    TableStatus VARCHAR(20) NOT NULL,
                    CurrentOrderID LONG,
                    LocationNote VARCHAR(80)
                )
                """);

        createTable(connection, "Customers", """
                CREATE TABLE Customers (
                    CustomerID COUNTER PRIMARY KEY,
                    FullName VARCHAR(120) NOT NULL,
                    Phone VARCHAR(30),
                    Email VARCHAR(120),
                    Address VARCHAR(255),
                    TotalOrders LONG,
                    TotalSpending DOUBLE,
                    RegistrationDate DATETIME,
                    Notes MEMO
                )
                """);

        createTable(connection, "Orders", """
                CREATE TABLE Orders (
                    OrderID COUNTER PRIMARY KEY,
                    OrderNumber VARCHAR(30) NOT NULL,
                    OrderDate DATETIME NOT NULL,
                    TableID LONG,
                    EmployeeID LONG,
                    CustomerID LONG,
                    OrderType VARCHAR(20) NOT NULL,
                    OrderStatus VARCHAR(20) NOT NULL,
                    PaymentStatus VARCHAR(20) NOT NULL,
                    Subtotal DOUBLE,
                    TaxAmount DOUBLE,
                    DiscountAmount DOUBLE,
                    TotalAmount DOUBLE,
                    DiscountIsPercent YESNO,
                    DiscountValue DOUBLE,
                    Notes MEMO
                )
                """);

        createTable(connection, "OrderItems", """
                CREATE TABLE OrderItems (
                    OrderItemID COUNTER PRIMARY KEY,
                    OrderID LONG NOT NULL,
                    MenuItemID LONG NOT NULL,
                    Quantity LONG NOT NULL,
                    UnitPrice DOUBLE NOT NULL,
                    LineTotal DOUBLE NOT NULL,
                    SpecialInstructions MEMO,
                    ItemStatus VARCHAR(20)
                )
                """);

        createTable(connection, "Payments", """
                CREATE TABLE Payments (
                    PaymentID COUNTER PRIMARY KEY,
                    OrderID LONG NOT NULL,
                    PaymentMethod VARCHAR(20) NOT NULL,
                    Amount DOUBLE NOT NULL,
                    TenderedAmount DOUBLE,
                    ChangeAmount DOUBLE,
                    PaidAt DATETIME,
                    ReferenceNote VARCHAR(120)
                )
                """);

        createTable(connection, "Suppliers", """
                CREATE TABLE Suppliers (
                    SupplierID COUNTER PRIMARY KEY,
                    SupplierName VARCHAR(120) NOT NULL,
                    Phone VARCHAR(30),
                    Email VARCHAR(120),
                    Address VARCHAR(255)
                )
                """);

        createTable(connection, "Inventory", """
                CREATE TABLE Inventory (
                    InventoryID COUNTER PRIMARY KEY,
                    IngredientName VARCHAR(120) NOT NULL,
                    CategoryName VARCHAR(80),
                    CurrentQuantity DOUBLE NOT NULL,
                    UnitName VARCHAR(20),
                    MinimumStock DOUBLE,
                    SupplierID LONG,
                    CostPerUnit DOUBLE,
                    LastUpdated DATETIME,
                    AllowNegative YESNO
                )
                """);

        createTable(connection, "InventoryTransactions", """
                CREATE TABLE InventoryTransactions (
                    TransactionID COUNTER PRIMARY KEY,
                    InventoryID LONG NOT NULL,
                    TransactionType VARCHAR(20) NOT NULL,
                    Quantity DOUBLE NOT NULL,
                    ReferenceNote VARCHAR(80),
                    Details MEMO,
                    CreatedAt DATETIME,
                    UserID LONG
                )
                """);

        createTable(connection, "RecipeComponents", """
                CREATE TABLE RecipeComponents (
                    RecipeID COUNTER PRIMARY KEY,
                    MenuItemID LONG NOT NULL,
                    InventoryID LONG NOT NULL,
                    QuantityUsed DOUBLE NOT NULL
                )
                """);

        createTable(connection, "Reservations", """
                CREATE TABLE Reservations (
                    ReservationID COUNTER PRIMARY KEY,
                    TableID LONG NOT NULL,
                    CustomerID LONG,
                    ReservationTime DATETIME NOT NULL,
                    PartySize LONG,
                    ReservationStatus VARCHAR(20),
                    Notes MEMO
                )
                """);

        createTable(connection, "Settings", """
                CREATE TABLE Settings (
                    SettingKey VARCHAR(80) PRIMARY KEY,
                    SettingValue MEMO
                )
                """);

        createIndex(connection, "CREATE UNIQUE INDEX idx_users_username ON Users(Username)");
        createIndex(connection, "CREATE UNIQUE INDEX idx_menuitems_code ON MenuItems(ItemCode)");
        createIndex(connection, "CREATE UNIQUE INDEX idx_tables_number ON DiningTables(TableNumber)");
        createIndex(connection, "CREATE UNIQUE INDEX idx_orders_number ON Orders(OrderNumber)");
        createIndex(connection, "CREATE INDEX idx_orders_date ON Orders(OrderDate)");
        createIndex(connection, "CREATE INDEX idx_orderitems_order ON OrderItems(OrderID)");

        SeedData.seedIfEmpty(connection);
    }

    private static void createTable(Connection connection, String name, String ddl) throws SQLException {
        if (tableExists(connection, name)) {
            return;
        }
        try (Statement st = connection.createStatement()) {
            st.executeUpdate(ddl);
            AppLogger.info("Created table " + name);
        }
    }

    private static void createIndex(Connection connection, String ddl) {
        try (Statement st = connection.createStatement()) {
            st.executeUpdate(ddl);
        } catch (SQLException ignored) {
            // Index already exists on subsequent launches.
        }
    }

    public static boolean tableExists(Connection connection, String name) throws SQLException {
        DatabaseMetaData meta = connection.getMetaData();
        try (ResultSet rs = meta.getTables(null, null, name, new String[]{"TABLE"})) {
            if (rs.next()) {
                return true;
            }
        }
        try (ResultSet rs = meta.getTables(null, null, name.toUpperCase(), new String[]{"TABLE"})) {
            return rs.next();
        }
    }
}
