package com.restaurant.dao;

import com.restaurant.database.DatabaseManager;
import com.restaurant.utils.AppException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

public abstract class DaoSupport {
    protected Connection connection() {
        return DatabaseManager.getConnection();
    }

    protected int generatedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                int id = rs.getInt(1);
                if (id > 0) {
                    return id;
                }
            }
        }
        try (Statement st = ps.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT @@IDENTITY")) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new SQLException("Failed to obtain generated key");
    }

    protected void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    protected Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    protected BigDecimal getMoney(ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        if (rs.wasNull()) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    protected AppException wrap(SQLException e) {
        return DatabaseManager.translate(e);
    }

    protected String containsPattern(String term) {
        if (term == null || term.isBlank()) {
            return "%";
        }
        String escaped = term.trim()
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
