package com.restaurant.dao;

import com.restaurant.database.DateTimes;
import com.restaurant.models.InventoryItem;
import com.restaurant.models.InventoryTransaction;
import com.restaurant.models.RecipeComponent;
import com.restaurant.models.Supplier;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InventoryDao extends DaoSupport {

    public List<InventoryItem> search(String term, boolean lowStockOnly) {
        StringBuilder sql = new StringBuilder("""
                SELECT i.InventoryID, i.IngredientName, i.CategoryName, i.CurrentQuantity, i.UnitName,
                       i.MinimumStock, i.SupplierID, s.SupplierName, i.CostPerUnit, i.LastUpdated, i.AllowNegative
                FROM Inventory i LEFT JOIN Suppliers s ON i.SupplierID = s.SupplierID
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (term != null && !term.isBlank()) {
            sql.append(" AND (i.IngredientName LIKE ? ESCAPE '!' OR i.CategoryName LIKE ? ESCAPE '!')");
            String like = containsPattern(term);
            params.add(like);
            params.add(like);
        }
        if (lowStockOnly) {
            sql.append(" AND i.CurrentQuantity <= i.MinimumStock");
        }
        sql.append(" ORDER BY i.IngredientName");
        List<InventoryItem> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapItem(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public Optional<InventoryItem> findById(int id) {
        String sql = """
                SELECT i.InventoryID, i.IngredientName, i.CategoryName, i.CurrentQuantity, i.UnitName,
                       i.MinimumStock, i.SupplierID, s.SupplierName, i.CostPerUnit, i.LastUpdated, i.AllowNegative
                FROM Inventory i LEFT JOIN Suppliers s ON i.SupplierID = s.SupplierID
                WHERE i.InventoryID = ?
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapItem(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public int insert(InventoryItem item) {
        String sql = """
                INSERT INTO Inventory (IngredientName, CategoryName, CurrentQuantity, UnitName, MinimumStock,
                    SupplierID, CostPerUnit, LastUpdated, AllowNegative)
                VALUES (?,?,?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, item);
            ps.executeUpdate();
            return generatedId(ps);
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void update(InventoryItem item) {
        String sql = """
                UPDATE Inventory SET IngredientName=?, CategoryName=?, CurrentQuantity=?, UnitName=?, MinimumStock=?,
                    SupplierID=?, CostPerUnit=?, LastUpdated=?, AllowNegative=?
                WHERE InventoryID=?
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            bind(ps, item);
            ps.setInt(10, item.getInventoryId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void delete(int id) {
        try (PreparedStatement tx = connection().prepareStatement("DELETE FROM InventoryTransactions WHERE InventoryID=?");
             PreparedStatement rec = connection().prepareStatement("DELETE FROM RecipeComponents WHERE InventoryID=?");
             PreparedStatement inv = connection().prepareStatement("DELETE FROM Inventory WHERE InventoryID=?")) {
            tx.setInt(1, id);
            tx.executeUpdate();
            rec.setInt(1, id);
            rec.executeUpdate();
            inv.setInt(1, id);
            inv.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void adjustQuantity(int inventoryId, BigDecimal newQty) {
        try (PreparedStatement ps = connection().prepareStatement(
                "UPDATE Inventory SET CurrentQuantity = ?, LastUpdated = ? WHERE InventoryID = ?")) {
            ps.setDouble(1, newQty.doubleValue());
            ps.setTimestamp(2, DateTimes.toTimestamp(LocalDateTime.now()));
            ps.setInt(3, inventoryId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void addTransaction(InventoryTransaction tx) {
        String sql = """
                INSERT INTO InventoryTransactions (InventoryID, TransactionType, Quantity, ReferenceNote, Details, CreatedAt, UserID)
                VALUES (?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setInt(1, tx.getInventoryId());
            ps.setString(2, tx.getTransactionType());
            ps.setDouble(3, tx.getQuantity().doubleValue());
            ps.setString(4, tx.getReferenceNote());
            ps.setString(5, tx.getDetails());
            ps.setTimestamp(6, DateTimes.toTimestamp(LocalDateTime.now()));
            setNullableInt(ps, 7, tx.getUserId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<InventoryTransaction> findTransactions(Integer inventoryId) {
        String sql = inventoryId == null
                ? """
                    SELECT t.*, i.IngredientName FROM InventoryTransactions t
                    INNER JOIN Inventory i ON t.InventoryID = i.InventoryID
                    ORDER BY t.CreatedAt DESC
                    """
                : """
                    SELECT t.*, i.IngredientName FROM InventoryTransactions t
                    INNER JOIN Inventory i ON t.InventoryID = i.InventoryID
                    WHERE t.InventoryID = ?
                    ORDER BY t.CreatedAt DESC
                    """;
        List<InventoryTransaction> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            if (inventoryId != null) {
                ps.setInt(1, inventoryId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InventoryTransaction tx = new InventoryTransaction();
                    tx.setTransactionId(rs.getInt("TransactionID"));
                    tx.setInventoryId(rs.getInt("InventoryID"));
                    tx.setIngredientName(rs.getString("IngredientName"));
                    tx.setTransactionType(rs.getString("TransactionType"));
                    tx.setQuantity(getMoney(rs, "Quantity"));
                    tx.setReferenceNote(rs.getString("ReferenceNote"));
                    tx.setDetails(rs.getString("Details"));
                    tx.setCreatedAt(DateTimes.toLocalDateTime(rs.getTimestamp("CreatedAt")));
                    tx.setUserId(getNullableInt(rs, "UserID"));
                    list.add(tx);
                }
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<RecipeComponent> findRecipe(int menuItemId) {
        String sql = """
                SELECT r.RecipeID, r.MenuItemID, r.InventoryID, r.QuantityUsed, i.IngredientName, i.UnitName
                FROM RecipeComponents r INNER JOIN Inventory i ON r.InventoryID = i.InventoryID
                WHERE r.MenuItemID = ?
                """;
        List<RecipeComponent> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setInt(1, menuItemId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RecipeComponent r = new RecipeComponent();
                    r.setRecipeId(rs.getInt("RecipeID"));
                    r.setMenuItemId(rs.getInt("MenuItemID"));
                    r.setInventoryId(rs.getInt("InventoryID"));
                    r.setQuantityUsed(BigDecimal.valueOf(rs.getDouble("QuantityUsed")));
                    r.setIngredientName(rs.getString("IngredientName"));
                    r.setUnitName(rs.getString("UnitName"));
                    list.add(r);
                }
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<Supplier> findSuppliers() {
        List<Supplier> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement("SELECT * FROM Suppliers ORDER BY SupplierName");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Supplier s = new Supplier();
                s.setSupplierId(rs.getInt("SupplierID"));
                s.setSupplierName(rs.getString("SupplierName"));
                s.setPhone(rs.getString("Phone"));
                s.setEmail(rs.getString("Email"));
                s.setAddress(rs.getString("Address"));
                list.add(s);
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    private void bind(PreparedStatement ps, InventoryItem item) throws SQLException {
        ps.setString(1, item.getIngredientName());
        ps.setString(2, item.getCategoryName());
        ps.setDouble(3, item.getCurrentQuantity().doubleValue());
        ps.setString(4, item.getUnitName());
        ps.setDouble(5, item.getMinimumStock().doubleValue());
        setNullableInt(ps, 6, item.getSupplierId());
        ps.setDouble(7, item.getCostPerUnit() == null ? 0 : item.getCostPerUnit().doubleValue());
        ps.setTimestamp(8, DateTimes.toTimestamp(LocalDateTime.now()));
        ps.setBoolean(9, item.isAllowNegative());
    }

    private InventoryItem mapItem(ResultSet rs) throws SQLException {
        InventoryItem item = new InventoryItem();
        item.setInventoryId(rs.getInt("InventoryID"));
        item.setIngredientName(rs.getString("IngredientName"));
        item.setCategoryName(rs.getString("CategoryName"));
        item.setCurrentQuantity(getMoney(rs, "CurrentQuantity"));
        item.setUnitName(rs.getString("UnitName"));
        item.setMinimumStock(getMoney(rs, "MinimumStock"));
        item.setSupplierId(getNullableInt(rs, "SupplierID"));
        item.setSupplierName(rs.getString("SupplierName"));
        item.setCostPerUnit(getMoney(rs, "CostPerUnit"));
        item.setLastUpdated(DateTimes.toLocalDateTime(rs.getTimestamp("LastUpdated")));
        item.setAllowNegative(rs.getBoolean("AllowNegative"));
        return item;
    }
}
