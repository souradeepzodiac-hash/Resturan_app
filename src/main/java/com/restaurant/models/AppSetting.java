package com.restaurant.models;

public class AppSetting {
    public static final String RESTAURANT_NAME = "restaurant.name";
    public static final String ADDRESS = "restaurant.address";
    public static final String PHONE = "restaurant.phone";
    public static final String TAX_RATE = "tax.rate";
    public static final String CURRENCY = "currency.symbol";
    public static final String RECEIPT_FOOTER = "receipt.footer";
    public static final String DEFAULT_TABLE_COUNT = "tables.defaultCount";
    public static final String BACKUP_LOCATION = "backup.location";
    public static final String ALLOW_NEGATIVE_STOCK = "inventory.allowNegative";

    private String settingKey;
    private String settingValue;

    public AppSetting() {
    }

    public AppSetting(String settingKey, String settingValue) {
        this.settingKey = settingKey;
        this.settingValue = settingValue;
    }

    public String getSettingKey() {
        return settingKey;
    }

    public void setSettingKey(String settingKey) {
        this.settingKey = settingKey;
    }

    public String getSettingValue() {
        return settingValue;
    }

    public void setSettingValue(String settingValue) {
        this.settingValue = settingValue;
    }
}
