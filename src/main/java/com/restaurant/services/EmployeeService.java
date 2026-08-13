package com.restaurant.services;

import com.restaurant.dao.EmployeeDao;
import com.restaurant.dao.UserDao;
import com.restaurant.models.Employee;
import com.restaurant.models.UserAccount;
import com.restaurant.security.PasswordHasher;
import com.restaurant.security.SessionContext;
import com.restaurant.security.UserRole;
import com.restaurant.utils.AppEvents;
import com.restaurant.utils.ValidationException;
import com.restaurant.utils.Validators;

import java.time.LocalDate;
import java.util.List;

public class EmployeeService {
    private final EmployeeDao employeeDao = new EmployeeDao();
    private final UserDao userDao = new UserDao();

    public List<Employee> search(String term) {
        return employeeDao.search(term);
    }

    public int save(Employee employee, String username, String password, UserRole role, boolean createLogin) {
        SessionContext.require(com.restaurant.security.AppModule.EMPLOYEES);
        Validators.requireText(employee.getFullName(), "Name");
        Validators.requirePhone(employee.getPhone(), false);
        Validators.requireEmail(employee.getEmail(), false);
        if (employee.getDateJoined() == null) {
            employee.setDateJoined(LocalDate.now());
        }
        if (employee.getEmployeeStatus() == null || employee.getEmployeeStatus().isBlank()) {
            employee.setEmployeeStatus("Active");
        }
        int employeeId;
        if (employee.getEmployeeId() == 0) {
            employeeId = employeeDao.insert(employee);
            employee.setEmployeeId(employeeId);
        } else {
            employeeDao.update(employee);
            employeeId = employee.getEmployeeId();
        }
        if (createLogin) {
            Validators.requireUsername(username);
            Integer excludeUser = employee.getUserId();
            if (userDao.usernameExists(username.trim(), excludeUser)) {
                throw new ValidationException("That username is already in use.");
            }
            int roleId = userDao.findRoleId(role.name())
                    .orElseThrow(() -> new ValidationException("Role was not found."));
            boolean willBeActive = "Active".equalsIgnoreCase(employee.getEmployeeStatus());
            if (employee.getUserId() != null) {
                guardLastAdministrator(employee.getUserId(), role, willBeActive);
            }
            if (employee.getUserId() == null) {
                Validators.requirePassword(password);
                UserAccount account = new UserAccount();
                account.setUsername(username.trim());
                account.setPasswordHash(PasswordHasher.hash(password));
                account.setRoleId(roleId);
                account.setEmployeeId(employeeId);
                account.setActive(willBeActive);
                account.setMustChangePassword(true);
                userDao.insert(account);
            } else {
                userDao.updateUsername(employee.getUserId(), username.trim());
                userDao.updateRoleAndStatus(employee.getUserId(), roleId, willBeActive);
            }
        }
        AppEvents.publish(AppEvents.EMPLOYEE_CHANGED);
        return employeeId;
    }

    public void disable(int employeeId) {
        SessionContext.require(com.restaurant.security.AppModule.EMPLOYEES);
        Employee employee = employeeDao.findById(employeeId)
                .orElseThrow(() -> new ValidationException("Employee was not found."));
        if (employee.getUserId() != null) {
            guardLastAdministrator(employee.getUserId(), employee.getRole(), false);
        }
        employee.setEmployeeStatus("Disabled");
        employeeDao.update(employee);
        if (employee.getUserId() != null) {
            int roleId = userDao.findRoleId(employee.getRole() == null ? UserRole.CASHIER.name() : employee.getRole().name())
                    .orElse(3);
            userDao.updateRoleAndStatus(employee.getUserId(), roleId, false);
        }
        AppEvents.publish(AppEvents.EMPLOYEE_CHANGED);
    }

    public void resetPassword(int userId, String newPassword) {
        SessionContext.require(com.restaurant.security.AppModule.EMPLOYEES);
        Validators.requirePassword(newPassword);
        userDao.updatePassword(userId, PasswordHasher.hash(newPassword), true);
    }

    public void changeRole(int userId, UserRole role, boolean active) {
        SessionContext.require(com.restaurant.security.AppModule.EMPLOYEES);
        guardLastAdministrator(userId, role, active);
        int roleId = userDao.findRoleId(role.name())
                .orElseThrow(() -> new ValidationException("Role was not found."));
        userDao.updateRoleAndStatus(userId, roleId, active);
        AppEvents.publish(AppEvents.EMPLOYEE_CHANGED);
    }

    private void guardLastAdministrator(int userId, UserRole nextRole, boolean nextActive) {
        UserAccount existing = userDao.findById(userId).orElse(null);
        if (existing == null || existing.getRole() != UserRole.ADMINISTRATOR || !existing.isActive()) {
            return;
        }
        boolean remainsAdmin = nextActive && nextRole == UserRole.ADMINISTRATOR;
        if (!remainsAdmin && userDao.countActiveAdministrators() <= 1) {
            throw new ValidationException("The last administrator account cannot be disabled or demoted.");
        }
    }
}
