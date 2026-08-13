package com.restaurant.database;

import com.restaurant.security.PasswordHasher;
import com.restaurant.utils.AppLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Inserts demo restaurant data on first run so every module can be tested immediately.
 */
public final class SeedData {
    public static final String DEFAULT_ADMIN_USER = "admin";
    public static final String DEFAULT_ADMIN_PASSWORD = "Admin@123";

    private SeedData() {
    }

    public static void seedIfEmpty(Connection connection) throws SQLException {
        if (count(connection, "SELECT COUNT(*) FROM Roles") > 0) {
            return;
        }
        AppLogger.info("Seeding sample restaurant data");
        insertRoles(connection);
        insertEmployeesAndUsers(connection);
        insertSettings(connection);
        insertCategories(connection);
        insertMenuItems(connection);
        insertTables(connection);
        insertSuppliers(connection);
        insertInventory(connection);
        insertRecipes(connection);
        insertCustomers(connection);
        insertSampleOrders(connection);
    }

    private static void insertRoles(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO Roles (RoleName, Description) VALUES (?, ?)")) {
            insert(ps, "ADMINISTRATOR", "Full access including employees, settings and backup");
            insert(ps, "MANAGER", "Operations, menu, inventory and full reports");
            insert(ps, "CASHIER", "POS, tables, customers and basic sales reports");
        }
    }

    private static void insertEmployeesAndUsers(Connection c) throws SQLException {
        Object[][] staff = {
                {"Ava Patel", "+1 555 0101", "ava.patel@goldenfork.com", "General Manager", "Active", "admin", 1, true},
                {"Marcus Chen", "+1 555 0102", "marcus.chen@goldenfork.com", "Floor Manager", "Active", "manager", 2, false},
                {"Sofia Alvarez", "+1 555 0103", "sofia.alvarez@goldenfork.com", "Cashier", "Active", "cashier", 3, false},
                {"Liam Okafor", "+1 555 0104", "liam.okafor@goldenfork.com", "Cashier", "Active", "liam", 3, false},
                {"Priya Shah", "+1 555 0105", "priya.shah@goldenfork.com", "Kitchen Lead", "Active", "priya", 2, false}
        };
        String today = LocalDate.now().minusYears(1).toString();
        for (Object[] row : staff) {
            int employeeId;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO Employees (FullName, Phone, Email, PositionTitle, EmployeeStatus, DateJoined) VALUES (?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, (String) row[0]);
                ps.setString(2, (String) row[1]);
                ps.setString(3, (String) row[2]);
                ps.setString(4, (String) row[3]);
                ps.setString(5, (String) row[4]);
                ps.setTimestamp(6, Timestamp.valueOf(LocalDate.parse(today).atStartOfDay()));
                ps.executeUpdate();
                employeeId = generatedId(ps);
            }
            String username = (String) row[5];
            int roleId = (Integer) row[6];
            boolean mustChange = (Boolean) row[7];
            String password = username.equals("admin") ? DEFAULT_ADMIN_PASSWORD
                    : username.equals("manager") ? "Manager@123"
                    : username.equals("cashier") ? "Cashier@123"
                    : "Staff@123";
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO Users (Username, PasswordHash, RoleID, EmployeeID, IsActive, MustChangePassword, CreatedAt) VALUES (?,?,?,?,?,?,?)")) {
                ps.setString(1, username);
                ps.setString(2, PasswordHasher.hash(password));
                ps.setInt(3, roleId);
                ps.setInt(4, employeeId);
                ps.setBoolean(5, true);
                ps.setBoolean(6, mustChange);
                ps.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now()));
                ps.executeUpdate();
            }
        }
    }

    private static void insertSettings(Connection c) throws SQLException {
        Object[][] rows = {
                {"restaurant.name", "The Golden Fork"},
                {"restaurant.address", "128 Market Street, Springfield"},
                {"restaurant.phone", "(555) 014-2288"},
                {"tax.rate", "10"},
                {"currency.symbol", "$"},
                {"receipt.footer", "Thank You! Please visit us again."},
                {"tables.defaultCount", "15"},
                {"backup.location", ""},
                {"inventory.allowNegative", "false"}
        };
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO Settings (SettingKey, SettingValue) VALUES (?, ?)")) {
            for (Object[] row : rows) {
                ps.setString(1, (String) row[0]);
                ps.setString(2, (String) row[1]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertCategories(Connection c) throws SQLException {
        String[] names = {"Starters", "Main Course", "Burgers", "Pizza", "Desserts", "Drinks", "Coffee", "Specials"};
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO MenuCategories (CategoryName, DisplayOrder, IsActive) VALUES (?,?,?)")) {
            for (int i = 0; i < names.length; i++) {
                ps.setString(1, names[i]);
                ps.setInt(2, i + 1);
                ps.setBoolean(3, true);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertMenuItems(Connection c) throws SQLException {
        Object[][] items = {
                {"ST-01", "Garlic Bread", 1, "Toasted baguette with garlic butter and herbs", 6.50, 1.80, 8, "Standard"},
                {"ST-02", "Tomato Bruschetta", 1, "Grilled bread, marinated tomatoes, basil", 8.00, 2.20, 10, "Standard"},
                {"ST-03", "Chicken Wings", 1, "Crispy wings with house hot sauce", 12.00, 4.50, 15, "Standard"},
                {"ST-04", "Caesar Salad", 1, "Romaine, parmesan, croutons, Caesar dressing", 9.50, 2.80, 10, "Standard"},
                {"MC-01", "Grilled Salmon", 2, "Atlantic salmon, lemon butter, seasonal vegetables", 22.00, 9.50, 20, "Standard"},
                {"MC-02", "Ribeye Steak", 2, "300g ribeye, peppercorn sauce, fries", 28.00, 13.00, 22, "Standard"},
                {"MC-03", "Chicken Alfredo", 2, "Fettuccine, grilled chicken, cream sauce", 16.50, 5.20, 16, "Standard"},
                {"MC-04", "Vegetable Stir Fry", 2, "Seasonal vegetables, jasmine rice, soy glaze", 14.00, 4.00, 14, "Standard"},
                {"MC-05", "Fish and Chips", 2, "Beer-battered cod, tartar, thick fries", 17.00, 6.00, 16, "Standard"},
                {"BG-01", "Classic Beef Burger", 3, "Angus beef, cheddar, lettuce, house sauce", 13.50, 4.80, 14, "Standard"},
                {"BG-02", "Chicken Burger", 3, "Crispy chicken, slaw, chipotle mayo", 12.50, 4.20, 14, "Standard"},
                {"BG-03", "Mushroom Swiss Burger", 3, "Beef, sauteed mushrooms, Swiss cheese", 14.50, 5.00, 15, "Standard"},
                {"PZ-01", "Margherita Pizza", 4, "San Marzano tomato, mozzarella, basil", 15.00, 4.00, 18, "Standard"},
                {"PZ-02", "Pepperoni Pizza", 4, "Tomato, mozzarella, pepperoni", 16.50, 4.80, 18, "Standard"},
                {"PZ-03", "BBQ Chicken Pizza", 4, "BBQ sauce, chicken, red onion, cilantro", 17.50, 5.40, 18, "Standard"},
                {"DS-01", "Chocolate Lava Cake", 5, "Warm chocolate cake, vanilla ice cream", 8.50, 2.10, 12, "Standard"},
                {"DS-02", "New York Cheesecake", 5, "Classic cheesecake, berry compote", 7.50, 2.00, 5, "Standard"},
                {"DS-03", "Tiramisu", 5, "Espresso-soaked ladyfingers, mascarpone", 8.00, 2.40, 5, "Standard"},
                {"DR-01", "House Cola", 6, "Fountain cola 16oz", 3.00, 0.60, 2, "Standard"},
                {"DR-02", "Sparkling Water", 6, "Bottled sparkling water", 3.50, 0.90, 1, "Standard"},
                {"DR-03", "Fresh Orange Juice", 6, "Freshly squeezed", 4.50, 1.20, 3, "Standard"},
                {"CF-01", "Espresso", 7, "Double shot", 3.00, 0.50, 3, "Standard"},
                {"CF-02", "Cappuccino", 7, "Espresso, steamed milk, foam", 4.25, 0.80, 4, "Standard"},
                {"CF-03", "Iced Latte", 7, "Espresso, milk, ice", 4.75, 0.90, 4, "Standard"},
                {"SP-01", "Chef Tasting Plate", 8, "Daily chef selection for two", 32.00, 12.00, 25, "Standard"},
                {"SP-02", "Weekend Brunch Bowl", 8, "Eggs, avocado, roasted potatoes, greens", 15.50, 4.60, 12, "Standard"}
        };
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO MenuItems (ItemCode, ItemName, CategoryID, Description, Price, CostPrice, IsAvailable, PrepTimeMinutes, TaxCategory, IsActive) VALUES (?,?,?,?,?,?,?,?,?,?)")) {
            for (Object[] row : items) {
                ps.setString(1, (String) row[0]);
                ps.setString(2, (String) row[1]);
                ps.setInt(3, (Integer) row[2]);
                ps.setString(4, (String) row[3]);
                ps.setDouble(5, (Double) row[4]);
                ps.setDouble(6, (Double) row[5]);
                ps.setBoolean(7, true);
                ps.setInt(8, (Integer) row[6]);
                ps.setString(9, (String) row[7]);
                ps.setBoolean(10, true);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertTables(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO DiningTables (TableNumber, Capacity, TableStatus, LocationNote) VALUES (?,?,?,?)")) {
            int[] capacities = {2, 2, 2, 4, 4, 4, 4, 4, 6, 6, 6, 8, 2, 4, 4};
            String[] zones = {"Window", "Window", "Patio", "Main", "Main", "Main", "Main", "Booth",
                    "Booth", "Garden", "Garden", "Private", "Bar", "Bar", "Patio"};
            for (int i = 0; i < 15; i++) {
                ps.setString(1, String.valueOf(i + 1));
                ps.setInt(2, capacities[i]);
                ps.setString(3, "Available");
                ps.setString(4, zones[i]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertSuppliers(Connection c) throws SQLException {
        Object[][] rows = {
                {"Valley Meats", "+1 555 2001", "orders@valleymeats.com", "40 Packer Road"},
                {"Greenfield Produce", "+1 555 2002", "sales@greenfield.com", "12 Orchard Lane"},
                {"Metro Beverage Co", "+1 555 2003", "hello@metrobev.com", "88 Dock Street"}
        };
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO Suppliers (SupplierName, Phone, Email, Address) VALUES (?,?,?,?)")) {
            for (Object[] row : rows) {
                ps.setString(1, (String) row[0]);
                ps.setString(2, (String) row[1]);
                ps.setString(3, (String) row[2]);
                ps.setString(4, (String) row[3]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertInventory(Connection c) throws SQLException {
        Object[][] rows = {
                {"Chicken", "Protein", 40.0, "kg", 10.0, 1, 6.50},
                {"Beef", "Protein", 28.0, "kg", 8.0, 1, 12.00},
                {"Salmon", "Protein", 12.0, "kg", 4.0, 1, 18.00},
                {"Cheese", "Dairy", 15.0, "kg", 5.0, 2, 8.00},
                {"Flour", "Dry Goods", 30.0, "kg", 8.0, 2, 1.20},
                {"Rice", "Dry Goods", 25.0, "kg", 6.0, 2, 1.80},
                {"Potatoes", "Produce", 40.0, "kg", 10.0, 2, 1.10},
                {"Tomatoes", "Produce", 18.0, "kg", 6.0, 2, 2.40},
                {"Cooking Oil", "Dry Goods", 20.0, "L", 5.0, 2, 3.20},
                {"Soft Drinks", "Beverage", 80.0, "can", 24.0, 3, 0.55},
                {"Coffee Beans", "Beverage", 8.0, "kg", 2.0, 3, 14.00},
                {"Lettuce", "Produce", 10.0, "kg", 3.0, 2, 2.10},
                {"Milk", "Dairy", 20.0, "L", 6.0, 2, 1.40},
                {"Buns", "Bakery", 48.0, "pc", 16.0, 2, 0.35}
        };
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO Inventory (IngredientName, CategoryName, CurrentQuantity, UnitName, MinimumStock, SupplierID, CostPerUnit, LastUpdated, AllowNegative) VALUES (?,?,?,?,?,?,?,?,?)")) {
            for (Object[] row : rows) {
                ps.setString(1, (String) row[0]);
                ps.setString(2, (String) row[1]);
                ps.setDouble(3, (Double) row[2]);
                ps.setString(4, (String) row[3]);
                ps.setDouble(5, (Double) row[4]);
                ps.setInt(6, (Integer) row[5]);
                ps.setDouble(7, (Double) row[6]);
                ps.setTimestamp(8, now);
                ps.setBoolean(9, false);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertRecipes(Connection c) throws SQLException {
        // MenuItemID is sequential from 1 matching insert order.
        Object[][] recipes = {
                {11, 1, 0.18}, {11, 14, 1.0}, {11, 4, 0.04}, {11, 12, 0.05},
                {10, 2, 0.20}, {10, 14, 1.0}, {10, 4, 0.04},
                {3, 1, 0.25}, {3, 9, 0.05},
                {6, 2, 0.30}, {6, 7, 0.20},
                {5, 3, 0.22},
                {13, 5, 0.18}, {13, 4, 0.12}, {13, 8, 0.10},
                {19, 10, 1.0},
                {22, 11, 0.02}, {23, 11, 0.02}, {23, 13, 0.15}
        };
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO RecipeComponents (MenuItemID, InventoryID, QuantityUsed) VALUES (?,?,?)")) {
            for (Object[] row : recipes) {
                ps.setInt(1, (Integer) row[0]);
                ps.setInt(2, (Integer) row[1]);
                ps.setDouble(3, (Double) row[2]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertCustomers(Connection c) throws SQLException {
        Object[][] rows = {
                {"Elena Rossi", "+1 555 3001", "elena.rossi@email.com", "14 Oak Avenue"},
                {"James Wright", "+1 555 3002", "james.w@email.com", "77 Pine Street"},
                {"Nora Kim", "+1 555 3003", "nora.kim@email.com", "9 Harbor Way"},
                {"Daniel Brooks", "+1 555 3004", "dbrooks@email.com", "221 Baker Road"},
                {"Amelia Hughes", "+1 555 3005", "amelia.h@email.com", "5 Riverside"},
                {"Omar Haddad", "+1 555 3006", "omar.h@email.com", "18 Cedar Court"}
        };
        Timestamp joined = Timestamp.valueOf(LocalDate.now().minusMonths(4).atStartOfDay());
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO Customers (FullName, Phone, Email, Address, TotalOrders, TotalSpending, RegistrationDate) VALUES (?,?,?,?,?,?,?)")) {
            for (Object[] row : rows) {
                ps.setString(1, (String) row[0]);
                ps.setString(2, (String) row[1]);
                ps.setString(3, (String) row[2]);
                ps.setString(4, (String) row[3]);
                ps.setInt(5, 0);
                ps.setDouble(6, 0);
                ps.setTimestamp(7, joined);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertSampleOrders(Connection c) throws SQLException {
        LocalDateTime today = LocalDate.now().atTime(12, 15);
        insertCompletedOrder(c, "ORD-000101", today.minusDays(2).withHour(13), 4, 3, 1, "Dine-in",
                new int[]{10, 19}, new int[]{2, 2}, 27.0, 2.70, 0, 29.70, "Cash");
        insertCompletedOrder(c, "ORD-000102", today.minusDays(1).withHour(19), null, 3, 2, "Takeaway",
                new int[]{11, 1, 19}, new int[]{1, 1, 1}, 22.0, 2.20, 0, 24.20, "Card");
        insertCompletedOrder(c, "ORD-000103", today.minusHours(3), 7, 2, 3, "Dine-in",
                new int[]{13, 23}, new int[]{1, 2}, 24.5, 2.45, 2.00, 24.95, "Card");
        insertOpenKitchenOrder(c, "ORD-000104", today.minusMinutes(18), 2, 3, null, "Dine-in",
                new int[]{6, 19}, new int[]{1, 2}, 34.0, 3.40, 0, 37.40);
    }

    private static void insertCompletedOrder(Connection c, String number, LocalDateTime when, Integer tableId,
                                             int employeeId, Integer customerId, String type,
                                             int[] itemIds, int[] qtys, double sub, double tax, double disc,
                                             double total, String method) throws SQLException {
        int orderId = insertOrder(c, number, when, tableId, employeeId, customerId, type,
                "Completed", "Paid", sub, tax, disc, total);
        insertItems(c, orderId, itemIds, qtys);
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO Payments (OrderID, PaymentMethod, Amount, TenderedAmount, ChangeAmount, PaidAt) VALUES (?,?,?,?,?,?)")) {
            ps.setInt(1, orderId);
            ps.setString(2, method);
            ps.setDouble(3, total);
            ps.setDouble(4, total);
            ps.setDouble(5, 0);
            ps.setTimestamp(6, Timestamp.valueOf(when.plusMinutes(40)));
            ps.executeUpdate();
        }
        if (customerId != null) {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE Customers SET TotalOrders = TotalOrders + 1, TotalSpending = TotalSpending + ? WHERE CustomerID = ?")) {
                ps.setDouble(1, total);
                ps.setInt(2, customerId);
                ps.executeUpdate();
            }
        }
    }

    private static void insertOpenKitchenOrder(Connection c, String number, LocalDateTime when, Integer tableId,
                                               int employeeId, Integer customerId, String type,
                                               int[] itemIds, int[] qtys, double sub, double tax, double disc,
                                               double total) throws SQLException {
        int orderId = insertOrder(c, number, when, tableId, employeeId, customerId, type,
                "Preparing", "Unpaid", sub, tax, disc, total);
        insertItems(c, orderId, itemIds, qtys);
        if (tableId != null) {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE DiningTables SET TableStatus = ?, CurrentOrderID = ? WHERE TableID = ?")) {
                ps.setString(1, "Occupied");
                ps.setInt(2, orderId);
                ps.setInt(3, tableId);
                ps.executeUpdate();
            }
        }
    }

    private static int insertOrder(Connection c, String number, LocalDateTime when, Integer tableId,
                                   int employeeId, Integer customerId, String type, String status,
                                   String pay, double sub, double tax, double disc, double total) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO Orders (OrderNumber, OrderDate, TableID, EmployeeID, CustomerID, OrderType, OrderStatus, PaymentStatus, Subtotal, TaxAmount, DiscountAmount, TotalAmount, DiscountIsPercent, DiscountValue) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, number);
            ps.setTimestamp(2, Timestamp.valueOf(when));
            if (tableId == null) {
                ps.setObject(3, null);
            } else {
                ps.setInt(3, tableId);
            }
            ps.setInt(4, employeeId);
            if (customerId == null) {
                ps.setObject(5, null);
            } else {
                ps.setInt(5, customerId);
            }
            ps.setString(6, type);
            ps.setString(7, status);
            ps.setString(8, pay);
            ps.setDouble(9, sub);
            ps.setDouble(10, tax);
            ps.setDouble(11, disc);
            ps.setDouble(12, total);
            ps.setBoolean(13, false);
            ps.setDouble(14, disc);
            ps.executeUpdate();
            return generatedId(ps);
        }
    }

    private static void insertItems(Connection c, int orderId, int[] itemIds, int[] qtys) throws SQLException {
        try (PreparedStatement lookup = c.prepareStatement("SELECT ItemName, Price FROM MenuItems WHERE ItemID = ?");
             PreparedStatement insert = c.prepareStatement(
                     "INSERT INTO OrderItems (OrderID, MenuItemID, Quantity, UnitPrice, LineTotal, ItemStatus) VALUES (?,?,?,?,?,?)")) {
            for (int i = 0; i < itemIds.length; i++) {
                lookup.setInt(1, itemIds[i]);
                try (ResultSet rs = lookup.executeQuery()) {
                    if (!rs.next()) {
                        continue;
                    }
                    double price = rs.getDouble("Price");
                    insert.setInt(1, orderId);
                    insert.setInt(2, itemIds[i]);
                    insert.setInt(3, qtys[i]);
                    insert.setDouble(4, price);
                    insert.setDouble(5, price * qtys[i]);
                    insert.setString(6, "Pending");
                    insert.executeUpdate();
                }
            }
        }
    }

    private static void insert(PreparedStatement ps, String a, String b) throws SQLException {
        ps.setString(1, a);
        ps.setString(2, b);
        ps.executeUpdate();
    }

    private static int count(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static int generatedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        try (Statement st = ps.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT @@IDENTITY")) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new SQLException("Could not read generated key");
    }
}
