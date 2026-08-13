package com.restaurant.dao;

import com.restaurant.models.DiningTable;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TableDao extends DaoSupport {

    public List<DiningTable> findAll() {
        String sql = """
                SELECT t.TableID, t.TableNumber, t.Capacity, t.TableStatus, t.CurrentOrderID, t.LocationNote,
                       o.OrderNumber, o.TotalAmount
                FROM DiningTables t LEFT JOIN Orders o ON t.CurrentOrderID = o.OrderID
                ORDER BY VAL(t.TableNumber), t.TableNumber
                """;
        List<DiningTable> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            // VAL() is Access-specific; fall back if the driver rejects it.
            return findAllUnsorted();
        }
    }

    private List<DiningTable> findAllUnsorted() {
        String sql = """
                SELECT t.TableID, t.TableNumber, t.Capacity, t.TableStatus, t.CurrentOrderID, t.LocationNote,
                       o.OrderNumber, o.TotalAmount
                FROM DiningTables t LEFT JOIN Orders o ON t.CurrentOrderID = o.OrderID
                ORDER BY t.TableNumber
                """;
        List<DiningTable> list = new ArrayList<>();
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

    public Optional<DiningTable> findById(int id) {
        String sql = """
                SELECT t.TableID, t.TableNumber, t.Capacity, t.TableStatus, t.CurrentOrderID, t.LocationNote,
                       o.OrderNumber, o.TotalAmount
                FROM DiningTables t LEFT JOIN Orders o ON t.CurrentOrderID = o.OrderID
                WHERE t.TableID = ?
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

    public int countByStatus(String status) {
        try (PreparedStatement ps = connection().prepareStatement(
                "SELECT COUNT(*) FROM DiningTables WHERE TableStatus = ?")) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void updateStatus(int tableId, String status, Integer currentOrderId) {
        try (PreparedStatement ps = connection().prepareStatement(
                "UPDATE DiningTables SET TableStatus = ?, CurrentOrderID = ? WHERE TableID = ?")) {
            ps.setString(1, status);
            setNullableInt(ps, 2, currentOrderId);
            ps.setInt(3, tableId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void clearOrder(int tableId) {
        updateStatus(tableId, DiningTable.AVAILABLE, null);
    }

    public int insert(DiningTable table) {
        String sql = "INSERT INTO DiningTables (TableNumber, Capacity, TableStatus, LocationNote) VALUES (?,?,?,?)";
        try (PreparedStatement ps = connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, table.getTableNumber());
            ps.setInt(2, table.getCapacity());
            ps.setString(3, table.getTableStatus() == null ? DiningTable.AVAILABLE : table.getTableStatus());
            ps.setString(4, table.getLocationNote());
            ps.executeUpdate();
            return generatedId(ps);
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    private DiningTable map(ResultSet rs) throws SQLException {
        DiningTable t = new DiningTable();
        t.setTableId(rs.getInt("TableID"));
        t.setTableNumber(rs.getString("TableNumber"));
        t.setCapacity(rs.getInt("Capacity"));
        t.setTableStatus(rs.getString("TableStatus"));
        t.setCurrentOrderId(getNullableInt(rs, "CurrentOrderID"));
        t.setLocationNote(rs.getString("LocationNote"));
        t.setCurrentOrderNumber(rs.getString("OrderNumber"));
        t.setCurrentTotal(getMoney(rs, "TotalAmount"));
        return t;
    }
}
