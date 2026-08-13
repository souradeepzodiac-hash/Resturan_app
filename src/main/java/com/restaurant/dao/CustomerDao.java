package com.restaurant.dao;

import com.restaurant.database.DateTimes;
import com.restaurant.models.Customer;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerDao extends DaoSupport {

    public List<Customer> search(String term) {
        String like = containsPattern(term);
        String sql = """
                SELECT * FROM Customers
                WHERE FullName LIKE ? ESCAPE '!' OR Phone LIKE ? ESCAPE '!' OR Email LIKE ? ESCAPE '!'
                ORDER BY FullName
                """;
        List<Customer> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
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

    public Optional<Customer> findById(int id) {
        try (PreparedStatement ps = connection().prepareStatement("SELECT * FROM Customers WHERE CustomerID = ?")) {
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

    public int insert(Customer customer) {
        String sql = """
                INSERT INTO Customers (FullName, Phone, Email, Address, TotalOrders, TotalSpending, RegistrationDate, Notes)
                VALUES (?,?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getPhone());
            ps.setString(3, customer.getEmail());
            ps.setString(4, customer.getAddress());
            ps.setInt(5, 0);
            ps.setDouble(6, 0);
            ps.setTimestamp(7, DateTimes.toTimestamp(customer.getRegistrationDate() == null
                    ? LocalDate.now() : customer.getRegistrationDate()));
            ps.setString(8, customer.getNotes());
            ps.executeUpdate();
            return generatedId(ps);
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void update(Customer customer) {
        String sql = "UPDATE Customers SET FullName=?, Phone=?, Email=?, Address=?, Notes=? WHERE CustomerID=?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getPhone());
            ps.setString(3, customer.getEmail());
            ps.setString(4, customer.getAddress());
            ps.setString(5, customer.getNotes());
            ps.setInt(6, customer.getCustomerId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void delete(int id) {
        try (PreparedStatement ps = connection().prepareStatement("DELETE FROM Customers WHERE CustomerID = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void deleteAll() {
        try (Statement st = connection().createStatement()) {
            st.executeUpdate("DELETE FROM Customers");
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void addSpending(int customerId, BigDecimal amount) {
        String sql = "UPDATE Customers SET TotalOrders = TotalOrders + 1, TotalSpending = TotalSpending + ? WHERE CustomerID = ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setDouble(1, amount.doubleValue());
            ps.setInt(2, customerId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    private Customer map(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setCustomerId(rs.getInt("CustomerID"));
        c.setFullName(rs.getString("FullName"));
        c.setPhone(rs.getString("Phone"));
        c.setEmail(rs.getString("Email"));
        c.setAddress(rs.getString("Address"));
        c.setTotalOrders(rs.getInt("TotalOrders"));
        c.setTotalSpending(getMoney(rs, "TotalSpending"));
        c.setRegistrationDate(DateTimes.toLocalDate(rs.getTimestamp("RegistrationDate")));
        c.setNotes(rs.getString("Notes"));
        return c;
    }
}
