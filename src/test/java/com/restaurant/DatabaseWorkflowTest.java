package com.restaurant;

import com.restaurant.config.SettingsCache;
import com.restaurant.dao.InventoryDao;
import com.restaurant.dao.MenuDao;
import com.restaurant.dao.OrderDao;
import com.restaurant.dao.TableDao;
import com.restaurant.database.DatabaseManager;
import com.restaurant.models.DiningTable;
import com.restaurant.models.InventoryItem;
import com.restaurant.models.MenuItem;
import com.restaurant.models.Payment;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.models.UserAccount;
import com.restaurant.security.SessionContext;
import com.restaurant.services.AuthService;
import com.restaurant.services.CustomerService;
import com.restaurant.services.EmployeeService;
import com.restaurant.services.InventoryService;
import com.restaurant.services.MenuService;
import com.restaurant.services.OrderService;
import com.restaurant.services.TableService;
import com.restaurant.utils.ValidationException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DatabaseWorkflowTest {
    private static Path tempDb;
    private static int createdOrderId;

    @BeforeAll
    static void setup() throws Exception {
        tempDb = Files.createTempFile("rms-test-", ".accdb");
        Files.deleteIfExists(tempDb);
        DatabaseManager.initialize(tempDb);
        SettingsCache.reload();
        UserAccount admin = new AuthService().login("admin", "Admin@123");
        assertTrue(admin.isMustChangePassword());
    }

    @AfterAll
    static void tearDown() {
        SessionContext.logout();
        DatabaseManager.closeQuietly();
    }

    @Test
    @Order(1)
    void loginRejectsBadPassword() {
        assertThrows(ValidationException.class, () -> new AuthService().login("admin", "wrong"));
        new AuthService().login("admin", "Admin@123");
    }

    @Test
    @Order(2)
    void menuCrudAndUnavailableBlock() {
        MenuService menu = new MenuService();
        MenuItem item = new MenuItem();
        item.setItemCode("TST-01");
        item.setItemName("Test Tacos");
        item.setCategoryId(1);
        item.setPrice(new BigDecimal("9.50"));
        item.setCostPrice(new BigDecimal("3.00"));
        item.setAvailable(true);
        item.setPrepTimeMinutes(8);
        item.setTaxCategory("Standard");
        int id = menu.save(item);
        assertTrue(id > 0);
        assertThrows(ValidationException.class, () -> {
            MenuItem dup = new MenuItem();
            dup.setItemCode("TST-01");
            dup.setItemName("Dup");
            dup.setCategoryId(1);
            dup.setPrice(BigDecimal.ONE);
            dup.setCostPrice(BigDecimal.ONE);
            menu.save(dup);
        });
        menu.setAvailable(id, false);
        MenuItem stored = new MenuDao().findById(id).orElseThrow();
        assertFalse(stored.isAvailable());
    }

    @Test
    @Order(3)
    void orderCreationKitchenAndPayment() {
        OrderService orders = new OrderService();
        MenuItem burger = new MenuDao().search("Chicken Burger", null, true).get(0);
        RestaurantOrder draft = orders.createDraft(RestaurantOrder.DINE_IN, 5, 1);
        orders.addItem(draft, burger.getItemId(), 2, "No onions");
        assertEquals(0, new BigDecimal("25.00").compareTo(draft.getSubtotal()));
        RestaurantOrder sent = orders.sendToKitchen(draft);
        createdOrderId = sent.getOrderId();
        assertNotNull(sent.getOrderNumber());
        assertEquals(DiningTable.OCCUPIED, new TableDao().findById(5).orElseThrow().getTableStatus());
        orders.setKitchenStatus(sent.getOrderId(), RestaurantOrder.PREPARING);
        orders.setKitchenStatus(sent.getOrderId(), RestaurantOrder.READY);
        RestaurantOrder paid = orders.completeWithPayment(sent.getOrderId(), Payment.CARD, sent.getTotalAmount(), "VISA");
        assertEquals(RestaurantOrder.COMPLETED, paid.getOrderStatus());
        assertEquals(RestaurantOrder.PAYMENT_PAID, paid.getPaymentStatus());
        assertEquals(DiningTable.CLEANING, new TableDao().findById(5).orElseThrow().getTableStatus());
    }

    @Test
    @Order(4)
    void cannotCompleteWithoutPaymentAmount() {
        OrderService orders = new OrderService();
        MenuItem cola = new MenuDao().search("House Cola", null, true).get(0);
        RestaurantOrder draft = orders.createDraft(RestaurantOrder.TAKEAWAY, null, null);
        orders.addItem(draft, cola.getItemId(), 1, null);
        RestaurantOrder sent = orders.sendToKitchen(draft);
        assertThrows(ValidationException.class,
                () -> orders.completeWithPayment(sent.getOrderId(), Payment.CASH, new BigDecimal("0.50"), null));
    }

    @Test
    @Order(5)
    void inventoryDeductionAndLowStock() {
        InventoryService inventory = new InventoryService();
        InventoryItem chicken = inventory.search("Chicken", false).get(0);
        BigDecimal before = chicken.getCurrentQuantity();
        inventory.removeStock(chicken.getInventoryId(), new BigDecimal("1.00"), "test");
        InventoryItem after = new InventoryDao().findById(chicken.getInventoryId()).orElseThrow();
        assertTrue(after.getCurrentQuantity().compareTo(before) < 0);
        inventory.addStock(chicken.getInventoryId(), new BigDecimal("1.00"), "restore");
        List<InventoryItem> low = inventory.lowStock();
        assertNotNull(low);
    }

    @Test
    @Order(6)
    void tableStatusUpdates() {
        TableService tables = new TableService();
        tables.markStatus(3, DiningTable.RESERVED);
        assertEquals(DiningTable.RESERVED, tables.require(3).getTableStatus());
        tables.markStatus(3, DiningTable.AVAILABLE);
        assertEquals(DiningTable.AVAILABLE, tables.require(3).getTableStatus());
    }

    @Test
    @Order(7)
    void reportCalculationsHaveSeededSales() {
        BigDecimal sales = new OrderDao().sumSalesBetween(
                LocalDate.now().minusDays(7).atStartOfDay(),
                LocalDate.now().plusDays(1).atStartOfDay());
        assertTrue(sales.compareTo(BigDecimal.ZERO) > 0);
        assertFalse(new OrderDao().topSelling(LocalDate.now().minusDays(30), LocalDate.now(), 5).isEmpty());
    }

    @Test
    @Order(8)
    void rejectsDoublePaymentAndUnknownMethod() {
        OrderService orders = new OrderService();
        MenuItem cola = new MenuDao().search("House Cola", null, true).get(0);
        RestaurantOrder draft = orders.createDraft(RestaurantOrder.TAKEAWAY, null, null);
        orders.addItem(draft, cola.getItemId(), 1, null);
        RestaurantOrder sent = orders.sendToKitchen(draft);
        assertThrows(ValidationException.class,
                () -> orders.completeWithPayment(sent.getOrderId(), "Crypto", sent.getTotalAmount(), null));
        orders.completeWithPayment(sent.getOrderId(), Payment.CARD, sent.getTotalAmount(), "ok");
        assertThrows(ValidationException.class,
                () -> orders.completeWithPayment(sent.getOrderId(), Payment.CARD, sent.getTotalAmount(), "again"));
    }

    @Test
    @Order(9)
    void lastAdministratorCannotBeDisabled() {
        EmployeeService employees = new EmployeeService();
        assertThrows(ValidationException.class, () -> employees.disable(1));
    }

    @Test
    @Order(10)
    void lockoutAfterRepeatedFailedLogins() {
        com.restaurant.services.AuthService.resetFailuresForTests();
        AuthService auth = new AuthService();
        for (int i = 0; i < AuthService.MAX_FAILED_ATTEMPTS; i++) {
            assertThrows(ValidationException.class, () -> auth.login("nobody", "wrong-pass-99"));
        }
        ValidationException locked = assertThrows(ValidationException.class,
                () -> auth.login("nobody", "wrong-pass-99"));
        assertTrue(locked.getMessage().toLowerCase().contains("too many"));
        com.restaurant.services.AuthService.resetFailuresForTests();
    }

    @Test
    @Order(11)
    void canDeleteCustomerWithOrdersAndPayments() {
        OrderService orders = new OrderService();
        CustomerService customers = new CustomerService();
        com.restaurant.models.Customer guest = new com.restaurant.models.Customer();
        guest.setFullName("Temp Guest");
        guest.setPhone("+1 555 0100");
        int customerId = customers.save(guest);
        MenuItem cola = new MenuDao().search("House Cola", null, true).get(0);
        RestaurantOrder draft = orders.createDraft(RestaurantOrder.TAKEAWAY, null, customerId);
        orders.addItem(draft, cola.getItemId(), 1, null);
        RestaurantOrder sent = orders.sendToKitchen(draft);
        orders.completeWithPayment(sent.getOrderId(), Payment.CARD, sent.getTotalAmount(), "wipe");
        customers.delete(customerId);
        assertTrue(customers.search("Temp Guest").isEmpty());
        assertTrue(orders.search(sent.getOrderNumber(), null, null, null).isEmpty());
    }

    @Test
    @Order(12)
    void newAccountIsSeparateFromExistingLogin() {
        AuthService auth = new AuthService();
        UserAccount created = auth.register("New Cashier", "newcashier", "Welcome1", "Welcome1", "+1 555 0199");
        assertEquals("newcashier", created.getUsername());
        assertThrows(ValidationException.class,
                () -> auth.register("Copy", "newcashier", "Welcome1", "Welcome1", null));
        assertThrows(ValidationException.class,
                () -> auth.register("Copy", "admin", "Welcome1", "Welcome1", null));
        UserAccount signedIn = auth.login("newcashier", "Welcome1");
        assertEquals("newcashier", signedIn.getUsername());
        assertFalse(signedIn.isMustChangePassword());
    }
}
