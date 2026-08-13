package com.restaurant.services;

import com.restaurant.config.SettingsCache;
import com.restaurant.dao.SettingsDao;
import com.restaurant.models.AppSetting;
import com.restaurant.security.AppModule;
import com.restaurant.security.SessionContext;
import com.restaurant.utils.AppEvents;
import com.restaurant.utils.Validators;

import java.util.LinkedHashMap;
import java.util.Map;

public class SettingsService {
    private final SettingsDao settingsDao = new SettingsDao();

    public Map<String, String> load() {
        return settingsDao.loadAll();
    }

    public void save(String name, String address, String phone, String taxRate, String currency,
                     String footer, String tableCount, String backupLocation, boolean allowNegative) {
        SessionContext.require(AppModule.SETTINGS);
        Validators.requireText(name, "Restaurant name");
        try {
            double rate = Double.parseDouble(taxRate);
            if (rate < 0 || rate > 100) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            throw new com.restaurant.utils.ValidationException("Tax rate must be a number between 0 and 100.");
        }
        Map<String, String> values = new LinkedHashMap<>();
        values.put(AppSetting.RESTAURANT_NAME, name.trim());
        values.put(AppSetting.ADDRESS, address == null ? "" : address.trim());
        values.put(AppSetting.PHONE, phone == null ? "" : phone.trim());
        values.put(AppSetting.TAX_RATE, taxRate.trim());
        values.put(AppSetting.CURRENCY, currency == null || currency.isBlank() ? "$" : currency.trim());
        values.put(AppSetting.RECEIPT_FOOTER, footer == null ? "" : footer);
        values.put(AppSetting.DEFAULT_TABLE_COUNT, tableCount == null ? "15" : tableCount);
        values.put(AppSetting.BACKUP_LOCATION, backupLocation == null ? "" : backupLocation);
        values.put(AppSetting.ALLOW_NEGATIVE_STOCK, Boolean.toString(allowNegative));
        settingsDao.saveAll(values);
        SettingsCache.reload();
        AppEvents.publish(AppEvents.SETTINGS_CHANGED);
    }
}
