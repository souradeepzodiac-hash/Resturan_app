package com.restaurant.dao;

import com.restaurant.database.DateTimes;
import com.restaurant.models.UserAccount;
import com.restaurant.security.UserRole;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao extends DaoSupport {

    public Optional<UserAccount> findByUsername(String username) {
        String sql = """
                SELECT u.UserID, u.Username, u.PasswordHash, u.RoleID, r.RoleName, u.EmployeeID,
                       e.FullName, u.IsActive, u.MustChangePassword, u.LastLogin, u.CreatedAt
                FROM (Users u INNER JOIN Roles r ON u.RoleID = r.RoleID)
                LEFT JOIN Employees e ON u.EmployeeID = e.EmployeeID
                WHERE u.Username = ?
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public Optional<UserAccount> findById(int userId) {
        String sql = """
                SELECT u.UserID, u.Username, u.PasswordHash, u.RoleID, r.RoleName, u.EmployeeID,
                       e.FullName, u.IsActive, u.MustChangePassword, u.LastLogin, u.CreatedAt
                FROM (Users u INNER JOIN Roles r ON u.RoleID = r.RoleID)
                LEFT JOIN Employees e ON u.EmployeeID = e.EmployeeID
                WHERE u.UserID = ?
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public boolean usernameExists(String username, Integer excludeUserId) {
        String sql = excludeUserId == null
                ? "SELECT COUNT(*) FROM Users WHERE Username = ?"
                : "SELECT COUNT(*) FROM Users WHERE Username = ? AND UserID <> ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, username);
            if (excludeUserId != null) {
                ps.setInt(2, excludeUserId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public int insert(UserAccount user) {
        String sql = """
                INSERT INTO Users (Username, PasswordHash, RoleID, EmployeeID, IsActive, MustChangePassword, CreatedAt)
                VALUES (?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setInt(3, user.getRoleId());
            setNullableInt(ps, 4, user.getEmployeeId() == 0 ? null : user.getEmployeeId());
            ps.setBoolean(5, user.isActive());
            ps.setBoolean(6, user.isMustChangePassword());
            ps.setTimestamp(7, DateTimes.toTimestamp(LocalDateTime.now()));
            ps.executeUpdate();
            return generatedId(ps);
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void updatePassword(int userId, String hash, boolean mustChange) {
        String sql = "UPDATE Users SET PasswordHash = ?, MustChangePassword = ? WHERE UserID = ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setBoolean(2, mustChange);
            ps.setInt(3, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void updateLastLogin(int userId) {
        String sql = "UPDATE Users SET LastLogin = ? WHERE UserID = ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setTimestamp(1, DateTimes.toTimestamp(LocalDateTime.now()));
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void updateRoleAndStatus(int userId, int roleId, boolean active) {
        String sql = "UPDATE Users SET RoleID = ?, IsActive = ? WHERE UserID = ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setInt(1, roleId);
            ps.setBoolean(2, active);
            ps.setInt(3, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<UserAccount> findAll() {
        String sql = """
                SELECT u.UserID, u.Username, u.PasswordHash, u.RoleID, r.RoleName, u.EmployeeID,
                       e.FullName, u.IsActive, u.MustChangePassword, u.LastLogin, u.CreatedAt
                FROM (Users u INNER JOIN Roles r ON u.RoleID = r.RoleID)
                LEFT JOIN Employees e ON u.EmployeeID = e.EmployeeID
                ORDER BY u.Username
                """;
        List<UserAccount> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void updateUsername(int userId, String username) {
        try (PreparedStatement ps = connection().prepareStatement(
                "UPDATE Users SET Username = ? WHERE UserID = ?")) {
            ps.setString(1, username);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public int countActiveAdministrators() {
        String sql = """
                SELECT COUNT(*) FROM Users u INNER JOIN Roles r ON u.RoleID = r.RoleID
                WHERE r.RoleName = 'ADMINISTRATOR' AND u.IsActive = TRUE
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public Optional<Integer> findRoleId(String roleName) {
        try (PreparedStatement ps = connection().prepareStatement("SELECT RoleID FROM Roles WHERE RoleName = ?")) {
            ps.setString(1, roleName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getInt(1));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    private UserAccount map(ResultSet rs) throws SQLException {
        UserAccount user = new UserAccount();
        user.setUserId(rs.getInt("UserID"));
        user.setUsername(rs.getString("Username"));
        user.setPasswordHash(rs.getString("PasswordHash"));
        user.setRoleId(rs.getInt("RoleID"));
        user.setRole(UserRole.fromName(rs.getString("RoleName")));
        user.setEmployeeId(getNullableInt(rs, "EmployeeID"));
        user.setEmployeeName(rs.getString("FullName"));
        user.setActive(rs.getBoolean("IsActive"));
        user.setMustChangePassword(rs.getBoolean("MustChangePassword"));
        user.setLastLogin(DateTimes.toLocalDateTime(rs.getTimestamp("LastLogin")));
        user.setCreatedAt(DateTimes.toLocalDateTime(rs.getTimestamp("CreatedAt")));
        return user;
    }
}
