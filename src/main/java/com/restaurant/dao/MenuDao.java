package com.restaurant.dao;

import com.restaurant.models.MenuCategory;
import com.restaurant.models.MenuItem;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MenuDao extends DaoSupport {

    public List<MenuCategory> findCategories(boolean activeOnly) {
        String sql = activeOnly
                ? "SELECT * FROM MenuCategories WHERE IsActive = TRUE ORDER BY DisplayOrder, CategoryName"
                : "SELECT * FROM MenuCategories ORDER BY DisplayOrder, CategoryName";
        List<MenuCategory> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MenuCategory c = new MenuCategory();
                c.setCategoryId(rs.getInt("CategoryID"));
                c.setCategoryName(rs.getString("CategoryName"));
                c.setDisplayOrder(rs.getInt("DisplayOrder"));
                c.setActive(rs.getBoolean("IsActive"));
                list.add(c);
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<MenuItem> search(String term, Integer categoryId, Boolean availableOnly) {
        StringBuilder sql = new StringBuilder("""
                SELECT m.ItemID, m.ItemCode, m.ItemName, m.CategoryID, c.CategoryName, m.Description,
                       m.Price, m.CostPrice, m.IsAvailable, m.PrepTimeMinutes, m.TaxCategory, m.IsActive
                FROM MenuItems m INNER JOIN MenuCategories c ON m.CategoryID = c.CategoryID
                WHERE m.IsActive = TRUE
                """);
        List<Object> params = new ArrayList<>();
        if (term != null && !term.isBlank()) {
            sql.append(" AND (m.ItemName LIKE ? ESCAPE '!' OR m.ItemCode LIKE ? ESCAPE '!' OR m.Description LIKE ? ESCAPE '!')");
            String like = containsPattern(term);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (categoryId != null) {
            sql.append(" AND m.CategoryID = ?");
            params.add(categoryId);
        }
        if (Boolean.TRUE.equals(availableOnly)) {
            sql.append(" AND m.IsAvailable = TRUE");
        }
        sql.append(" ORDER BY c.DisplayOrder, m.ItemName");
        List<MenuItem> list = new ArrayList<>();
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

    public Optional<MenuItem> findById(int id) {
        String sql = """
                SELECT m.ItemID, m.ItemCode, m.ItemName, m.CategoryID, c.CategoryName, m.Description,
                       m.Price, m.CostPrice, m.IsAvailable, m.PrepTimeMinutes, m.TaxCategory, m.IsActive
                FROM MenuItems m INNER JOIN MenuCategories c ON m.CategoryID = c.CategoryID
                WHERE m.ItemID = ?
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

    public boolean itemCodeExists(String code, Integer excludeId) {
        String sql = excludeId == null
                ? "SELECT COUNT(*) FROM MenuItems WHERE ItemCode = ?"
                : "SELECT COUNT(*) FROM MenuItems WHERE ItemCode = ? AND ItemID <> ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, code);
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public int insert(MenuItem item) {
        String sql = """
                INSERT INTO MenuItems (ItemCode, ItemName, CategoryID, Description, Price, CostPrice,
                    IsAvailable, PrepTimeMinutes, TaxCategory, IsActive)
                VALUES (?,?,?,?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, item);
            ps.executeUpdate();
            return generatedId(ps);
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void update(MenuItem item) {
        String sql = """
                UPDATE MenuItems SET ItemCode=?, ItemName=?, CategoryID=?, Description=?, Price=?, CostPrice=?,
                    IsAvailable=?, PrepTimeMinutes=?, TaxCategory=?, IsActive=?
                WHERE ItemID=?
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            bind(ps, item);
            ps.setInt(11, item.getItemId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void setAvailable(int itemId, boolean available) {
        try (PreparedStatement ps = connection().prepareStatement(
                "UPDATE MenuItems SET IsAvailable = ? WHERE ItemID = ?")) {
            ps.setBoolean(1, available);
            ps.setInt(2, itemId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void softDelete(int itemId) {
        try (PreparedStatement ps = connection().prepareStatement(
                "UPDATE MenuItems SET IsActive = FALSE, IsAvailable = FALSE WHERE ItemID = ?")) {
            ps.setInt(1, itemId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    private void bind(PreparedStatement ps, MenuItem item) throws SQLException {
        ps.setString(1, item.getItemCode());
        ps.setString(2, item.getItemName());
        ps.setInt(3, item.getCategoryId());
        ps.setString(4, item.getDescription());
        ps.setDouble(5, item.getPrice().doubleValue());
        ps.setDouble(6, item.getCostPrice() == null ? 0 : item.getCostPrice().doubleValue());
        ps.setBoolean(7, item.isAvailable());
        ps.setInt(8, item.getPrepTimeMinutes());
        ps.setString(9, item.getTaxCategory());
        ps.setBoolean(10, item.isActive());
    }

    private MenuItem mapItem(ResultSet rs) throws SQLException {
        MenuItem item = new MenuItem();
        item.setItemId(rs.getInt("ItemID"));
        item.setItemCode(rs.getString("ItemCode"));
        item.setItemName(rs.getString("ItemName"));
        item.setCategoryId(rs.getInt("CategoryID"));
        item.setCategoryName(rs.getString("CategoryName"));
        item.setDescription(rs.getString("Description"));
        item.setPrice(getMoney(rs, "Price"));
        item.setCostPrice(getMoney(rs, "CostPrice"));
        item.setAvailable(rs.getBoolean("IsAvailable"));
        item.setPrepTimeMinutes(rs.getInt("PrepTimeMinutes"));
        item.setTaxCategory(rs.getString("TaxCategory"));
        item.setActive(rs.getBoolean("IsActive"));
        return item;
    }
}
