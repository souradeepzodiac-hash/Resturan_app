package com.restaurant;

import com.restaurant.security.AppModule;
import com.restaurant.security.UserRole;
import com.restaurant.utils.ValidationException;
import com.restaurant.utils.Validators;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidatorsAndRoleTest {
    @Test
    void validatesEmailAndPhone() {
        Validators.requireEmail("ava@goldenfork.com", true);
        Validators.requirePhone("+1 555 0101", true);
        assertThrows(ValidationException.class, () -> Validators.requireEmail("not-an-email", true));
        assertThrows(ValidationException.class, () -> Validators.requirePhone("12", true));
    }

    @Test
    void passwordPolicy() {
        Validators.requirePassword("Admin@123");
        assertThrows(ValidationException.class, () -> Validators.requirePassword("short"));
        assertThrows(ValidationException.class, () -> Validators.requirePassword("allletters"));
    }

    @Test
    void roleAccessMatchesSpecification() {
        assertTrue(UserRole.ADMINISTRATOR.canAccess(AppModule.EMPLOYEES));
        assertTrue(UserRole.ADMINISTRATOR.canAccess(AppModule.SETTINGS));
        assertFalse(UserRole.MANAGER.canAccess(AppModule.EMPLOYEES));
        assertFalse(UserRole.MANAGER.canAccess(AppModule.SETTINGS));
        assertTrue(UserRole.MANAGER.canAccess(AppModule.INVENTORY));
        assertTrue(UserRole.CASHIER.canAccess(AppModule.POS));
        assertTrue(UserRole.CASHIER.canAccess(AppModule.REPORTS));
        assertFalse(UserRole.CASHIER.canAccess(AppModule.MENU));
        assertFalse(UserRole.CASHIER.canAccess(AppModule.DASHBOARD));
    }
}
