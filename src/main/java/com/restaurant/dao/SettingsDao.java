package com.restaurant.dao;

import com.restaurant.models.AppSetting;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class SettingsDao extends DaoSupport {

    public Map<String, String> loadAll() {
        Map<String, String> map = new LinkedHashMap<>();
        try (PreparedStatement ps = connection().prepareStatement("SELECT SettingKey, SettingValue FROM Settings");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("SettingKey"), rs.getString("SettingValue"));
            }
            return map;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public String get(String key, String fallback) {
        try (PreparedStatement ps = connection().prepareStatement(
                "SELECT SettingValue FROM Settings WHERE SettingKey = ?")) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String value = rs.getString(1);
                    return value == null ? fallback : value;
                }
                return fallback;
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void upsert(String key, String value) {
        try (PreparedStatement update = connection().prepareStatement(
                "UPDATE Settings SET SettingValue = ? WHERE SettingKey = ?")) {
            update.setString(1, value);
            update.setString(2, key);
            int changed = update.executeUpdate();
            if (changed == 0) {
                try (PreparedStatement insert = connection().prepareStatement(
                        "INSERT INTO Settings (SettingKey, SettingValue) VALUES (?, ?)")) {
                    insert.setString(1, key);
                    insert.setString(2, value);
                    insert.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void saveAll(Map<String, String> values) {
        for (Map.Entry<String, String> entry : values.entrySet()) {
            upsert(entry.getKey(), entry.getValue());
        }
    }

    public AppSetting asSetting(String key, String value) {
        return new AppSetting(key, value);
    }
}
