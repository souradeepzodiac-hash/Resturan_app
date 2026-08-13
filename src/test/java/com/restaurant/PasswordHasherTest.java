package com.restaurant;

import com.restaurant.security.PasswordHasher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {
    @Test
    void hashesAreNotPlainText() {
        String hash = PasswordHasher.hash("Admin@123");
        assertFalse(hash.contains("Admin@123"));
        assertTrue(hash.contains(":"));
    }

    @Test
    void samePasswordVerifies() {
        String hash = PasswordHasher.hash("Staff@123");
        assertTrue(PasswordHasher.verify("Staff@123", hash));
        assertFalse(PasswordHasher.verify("wrong-pass", hash));
    }

    @Test
    void differentSaltsProduceDifferentHashes() {
        String a = PasswordHasher.hash("same-password-1");
        String b = PasswordHasher.hash("same-password-1");
        assertNotEquals(a, b);
        assertTrue(PasswordHasher.verify("same-password-1", a));
        assertTrue(PasswordHasher.verify("same-password-1", b));
    }

    @Test
    void rejectsMalformedStoredValue() {
        assertFalse(PasswordHasher.verify("x", "not-a-hash"));
        assertFalse(PasswordHasher.verify("x", null));
        assertFalse(PasswordHasher.verify(null, "1:aa:bb"));
    }

    @Test
    void rejectsExtremeIterationCounts() {
        assertFalse(PasswordHasher.verify("x", "1:YQ==:YQ=="));
        assertFalse(PasswordHasher.verify("x", "99999999:YQ==:YQ=="));
    }
}
