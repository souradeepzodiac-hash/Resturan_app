package com.restaurant.config;

import com.restaurant.dao.SettingsDao;
import com.restaurant.models.AppSetting;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SettingsCache {
    private static final Map<String, String> VALUES = new ConcurrentHashMap<>();

    private SettingsCache() {
    }

    public static void reload() {
        VALUES.clear();
        VALUES.putAll(new SettingsDao().loadAll());
    }

    public static String get(String key, String fallback) {
        if (VALUES.isEmpty()) {
            try {
                reload();
            } catch (Exception ignored) {
                return fallback;
            }
        }
        return VALUES.getOrDefault(key, fallback);
    }

    public static String restaurantName() {
        return get(AppSetting.RESTAURANT_NAME, "The Golden Fork");
    }

    public static String address() {
        return get(AppSetting.ADDRESS, "");
    }

    public static String phone() {
        return get(AppSetting.PHONE, "");
    }

    public static BigDecimal taxRate() {
        try {
            BigDecimal rate = new BigDecimal(get(AppSetting.TAX_RATE, "10"));
            if (rate.compareTo(BigDecimal.ZERO) < 0 || rate.compareTo(new BigDecimal("100")) > 0) {
                return new BigDecimal("10");
            }
            return rate;
        } catch (NumberFormatException e) {
            return new BigDecimal("10");
        }
    }

    public static String currency() {
        return get(AppSetting.CURRENCY, "$");
    }

    public static String receiptFooter() {
        return get(AppSetting.RECEIPT_FOOTER, "Thank You!");
    }

    public static String backupLocation() {
        return get(AppSetting.BACKUP_LOCATION, "");
    }

    public static boolean allowNegativeStock() {
        return Boolean.parseBoolean(get(AppSetting.ALLOW_NEGATIVE_STOCK, "false"));
    }
}
