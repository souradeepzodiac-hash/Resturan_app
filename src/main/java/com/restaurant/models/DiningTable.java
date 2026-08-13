package com.restaurant.models;

import java.math.BigDecimal;

public class DiningTable {
    public static final String AVAILABLE = "Available";
    public static final String OCCUPIED = "Occupied";
    public static final String RESERVED = "Reserved";
    public static final String CLEANING = "Cleaning";

    private int tableId;
    private String tableNumber;
    private int capacity;
    private String tableStatus;
    private Integer currentOrderId;
    private String currentOrderNumber;
    private BigDecimal currentTotal;
    private String locationNote;

    public int getTableId() {
        return tableId;
    }

    public void setTableId(int tableId) {
        this.tableId = tableId;
    }

    public String getTableNumber() {
        return tableNumber;
    }

    public void setTableNumber(String tableNumber) {
        this.tableNumber = tableNumber;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public String getTableStatus() {
        return tableStatus;
    }

    public void setTableStatus(String tableStatus) {
        this.tableStatus = tableStatus;
    }

    public Integer getCurrentOrderId() {
        return currentOrderId;
    }

    public void setCurrentOrderId(Integer currentOrderId) {
        this.currentOrderId = currentOrderId;
    }

    public String getCurrentOrderNumber() {
        return currentOrderNumber;
    }

    public void setCurrentOrderNumber(String currentOrderNumber) {
        this.currentOrderNumber = currentOrderNumber;
    }

    public BigDecimal getCurrentTotal() {
        return currentTotal;
    }

    public void setCurrentTotal(BigDecimal currentTotal) {
        this.currentTotal = currentTotal;
    }

    public String getLocationNote() {
        return locationNote;
    }

    public void setLocationNote(String locationNote) {
        this.locationNote = locationNote;
    }

    public boolean isAvailable() {
        return AVAILABLE.equalsIgnoreCase(tableStatus);
    }

    @Override
    public String toString() {
        return "Table " + tableNumber;
    }
}
