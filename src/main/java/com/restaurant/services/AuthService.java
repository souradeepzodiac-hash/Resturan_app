package com.restaurant.services;

import com.restaurant.dao.EmployeeDao;
import com.restaurant.dao.UserDao;
import com.restaurant.models.Employee;
import com.restaurant.models.UserAccount;
import com.restaurant.security.AppModule;
import com.restaurant.security.PasswordHasher;
import com.restaurant.security.SessionContext;
import com.restaurant.security.UserRole;
import com.restaurant.utils.AppLogger;
import com.restaurant.utils.ValidationException;
import com.restaurant.utils.Validators;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.prefs.Preferences;

public class AuthService {
    public static final String PREF_REMEMBERED_USER = "rememberedUsername";
    public static final int MAX_FAILED_ATTEMPTS = 5;
    static final long LOCKOUT_MILLIS = 5 * 60 * 1000L;
    private static final String DUMMY_HASH = PasswordHasher.hash("not-used-dummy-hash-value");
    private static final Map<String, FailureRecord> FAILURES = new ConcurrentHashMap<>();

    private final UserDao userDao = new UserDao();
    private final EmployeeDao employeeDao = new EmployeeDao();

    public UserAccount login(String username, String password) {
        Validators.requireText(username, "Username");
        Validators.requireText(password, "Password");
        String key = username.trim().toLowerCase();
        assertNotLocked(key);

        Optional<UserAccount> found = userDao.findByUsername(username.trim());
        boolean matches;
        if (found.isPresent()) {
            matches = PasswordHasher.verify(password, found.get().getPasswordHash());
        } else {
            // Same hashing work whether or not the account exists.
            PasswordHasher.verify(password, DUMMY_HASH);
            matches = false;
        }
        if (!matches) {
            registerFailure(key);
            throw new ValidationException("Invalid username or password.");
        }
        UserAccount user = found.get();
        if (!user.isActive()) {
            registerFailure(key);
            throw new ValidationException("This account has been disabled. Contact an administrator.");
        }
        FAILURES.remove(key);
        userDao.updateLastLogin(user.getUserId());
        SessionContext.login(user);
        AppLogger.info("User signed in: " + user.getUsername());
        return user;
    }

    public void logout() {
        AppLogger.info("User signed out: " + (SessionContext.isLoggedIn() ? SessionContext.getCurrentUser().getUsername() : "?"));
        SessionContext.logout();
    }

    /**
     * Self-service registration. New accounts are cashiers and cannot reuse an
     * existing username. Creating an account never overwrites another login.
     */
    public UserAccount register(String fullName, String username, String password, String confirmPassword, String phone) {
        Validators.requireText(fullName, "Full name");
        Validators.requireUsername(username);
        Validators.requirePassword(password);
        Validators.requirePhone(phone, false);
        if (confirmPassword == null || !password.equals(confirmPassword)) {
            throw new ValidationException("The new passwords do not match.");
        }
        String cleanUser = username.trim();
        if (userDao.usernameExists(cleanUser, null)) {
            throw new ValidationException("That username is already in use. Sign in and change your password, or choose a different username.");
        }
        int roleId = userDao.findRoleId(UserRole.CASHIER.name())
                .orElseThrow(() -> new ValidationException("The cashier role is missing from the database."));

        Employee employee = new Employee();
        employee.setFullName(fullName.trim());
        employee.setPhone(phone == null ? "" : phone.trim());
        employee.setPosition("Cashier");
        employee.setEmployeeStatus("Active");
        employee.setDateJoined(LocalDate.now());
        int employeeId = employeeDao.insert(employee);

        UserAccount account = new UserAccount();
        account.setUsername(cleanUser);
        account.setPasswordHash(PasswordHasher.hash(password));
        account.setRoleId(roleId);
        account.setEmployeeId(employeeId);
        account.setActive(true);
        account.setMustChangePassword(false);
        int userId = userDao.insert(account);
        account.setUserId(userId);
        account.setRole(UserRole.CASHIER);
        account.setEmployeeName(fullName.trim());
        AppLogger.info("New account registered: " + cleanUser);
        return account;
    }

    public void changePassword(int userId, String currentPassword, String newPassword) {
        if (!SessionContext.isLoggedIn() || SessionContext.getUserId() != userId) {
            throw new SecurityException("You can only change your own password.");
        }
        UserAccount user = userDao.findById(userId)
                .orElseThrow(() -> new ValidationException("User was not found."));
        if (!PasswordHasher.verify(currentPassword, user.getPasswordHash())) {
            throw new ValidationException("Current password is incorrect.");
        }
        Validators.requirePassword(newPassword);
        if (newPassword.equals(currentPassword)) {
            throw new ValidationException("Choose a new password that is different from the current one.");
        }
        userDao.updatePassword(userId, PasswordHasher.hash(newPassword), false);
        SessionContext.getCurrentUser().setMustChangePassword(false);
    }

    public void forceSetPassword(int userId, String newPassword) {
        SessionContext.require(AppModule.EMPLOYEES);
        Validators.requirePassword(newPassword);
        userDao.updatePassword(userId, PasswordHasher.hash(newPassword), true);
    }

    public void rememberUsername(String username, boolean remember) {
        Preferences prefs = Preferences.userNodeForPackage(AuthService.class);
        if (remember && username != null && !username.isBlank()) {
            prefs.put(PREF_REMEMBERED_USER, username.trim());
        } else {
            prefs.remove(PREF_REMEMBERED_USER);
        }
    }

    public String rememberedUsername() {
        return Preferences.userNodeForPackage(AuthService.class).get(PREF_REMEMBERED_USER, "");
    }

    public static void resetFailuresForTests() {
        FAILURES.clear();
    }

    private void assertNotLocked(String key) {
        FailureRecord record = FAILURES.get(key);
        if (record == null) {
            return;
        }
        if (record.count >= MAX_FAILED_ATTEMPTS) {
            long remaining = LOCKOUT_MILLIS - (System.currentTimeMillis() - record.firstLockAt);
            if (remaining > 0) {
                throw new ValidationException("Too many failed sign-in attempts. Try again in a few minutes.");
            }
            FAILURES.remove(key);
        }
    }

    private void registerFailure(String key) {
        FAILURES.compute(key, (k, existing) -> {
            long now = System.currentTimeMillis();
            if (existing == null || now - existing.firstLockAt > LOCKOUT_MILLIS) {
                return new FailureRecord(1, now);
            }
            existing.count++;
            if (existing.count == MAX_FAILED_ATTEMPTS) {
                existing.firstLockAt = now;
                AppLogger.warn("Account locked after failed sign-in attempts: " + k);
            }
            return existing;
        });
    }

    private static final class FailureRecord {
        int count;
        long firstLockAt;

        FailureRecord(int count, long firstLockAt) {
            this.count = count;
            this.firstLockAt = firstLockAt;
        }
    }
}
