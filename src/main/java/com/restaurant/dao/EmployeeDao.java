package com.restaurant.dao;

import com.restaurant.database.DateTimes;
import com.restaurant.models.Employee;
import com.restaurant.security.UserRole;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EmployeeDao extends DaoSupport {

    public List<Employee> search(String term) {
        String like = containsPattern(term);
        String sql = """
                SELECT e.EmployeeID, e.FullName, e.Phone, e.Email, e.PositionTitle, e.EmployeeStatus,
                       e.DateJoined, u.UserID, u.Username, r.RoleName, u.IsActive
                FROM (Employees e LEFT JOIN Users u ON u.EmployeeID = e.EmployeeID)
                LEFT JOIN Roles r ON u.RoleID = r.RoleID
                WHERE e.FullName LIKE ? ESCAPE '!' OR e.Phone LIKE ? ESCAPE '!'
                   OR e.Email LIKE ? ESCAPE '!' OR u.Username LIKE ? ESCAPE '!'
                ORDER BY e.FullName
                """;
        List<Employee> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public Optional<Employee> findById(int id) {
        String sql = """
                SELECT e.EmployeeID, e.FullName, e.Phone, e.Email, e.PositionTitle, e.EmployeeStatus,
                       e.DateJoined, u.UserID, u.Username, r.RoleName, u.IsActive
                FROM (Employees e LEFT JOIN Users u ON u.EmployeeID = e.EmployeeID)
                LEFT JOIN Roles r ON u.RoleID = r.RoleID
                WHERE e.EmployeeID = ?
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setInt(1, id);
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

    public int insert(Employee employee) {
        String sql = """
                INSERT INTO Employees (FullName, Phone, Email, PositionTitle, EmployeeStatus, DateJoined)
                VALUES (?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, employee);
            ps.executeUpdate();
            return generatedId(ps);
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void update(Employee employee) {
        String sql = """
                UPDATE Employees SET FullName=?, Phone=?, Email=?, PositionTitle=?, EmployeeStatus=?, DateJoined=?
                WHERE EmployeeID=?
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            bind(ps, employee);
            ps.setInt(7, employee.getEmployeeId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    private void bind(PreparedStatement ps, Employee employee) throws SQLException {
        ps.setString(1, employee.getFullName());
        ps.setString(2, employee.getPhone());
        ps.setString(3, employee.getEmail());
        ps.setString(4, employee.getPosition());
        ps.setString(5, employee.getEmployeeStatus());
        ps.setTimestamp(6, DateTimes.toTimestamp(employee.getDateJoined()));
    }

    private Employee map(ResultSet rs) throws SQLException {
        Employee e = new Employee();
        e.setEmployeeId(rs.getInt("EmployeeID"));
        e.setFullName(rs.getString("FullName"));
        e.setPhone(rs.getString("Phone"));
        e.setEmail(rs.getString("Email"));
        e.setPosition(rs.getString("PositionTitle"));
        e.setEmployeeStatus(rs.getString("EmployeeStatus"));
        e.setDateJoined(DateTimes.toLocalDate(rs.getTimestamp("DateJoined")));
        e.setUserId(getNullableInt(rs, "UserID"));
        e.setUsername(rs.getString("Username"));
        String role = rs.getString("RoleName");
        e.setRole(role == null ? null : UserRole.fromName(role));
        e.setUserActive(rs.getBoolean("IsActive"));
        return e;
    }
}
