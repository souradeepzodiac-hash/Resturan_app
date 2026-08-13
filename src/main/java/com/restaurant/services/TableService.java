package com.restaurant.services;

import com.restaurant.config.SettingsCache;
import com.restaurant.dao.OrderDao;
import com.restaurant.dao.TableDao;
import com.restaurant.models.DiningTable;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.security.AppModule;
import com.restaurant.security.SessionContext;
import com.restaurant.utils.AppEvents;
import com.restaurant.utils.Money;
import com.restaurant.utils.OrderCalculator;
import com.restaurant.utils.ValidationException;

import java.util.List;

public class TableService {
    private final TableDao tableDao = new TableDao();
    private final OrderDao orderDao = new OrderDao();

    public List<DiningTable> all() {
        return tableDao.findAll();
    }

    public DiningTable require(int tableId) {
        return tableDao.findById(tableId).orElseThrow(() -> new ValidationException("Table was not found."));
    }

    public int occupiedCount() {
        return tableDao.countByStatus(DiningTable.OCCUPIED);
    }

    public int availableCount() {
        return tableDao.countByStatus(DiningTable.AVAILABLE);
    }

    public void markStatus(int tableId, String status) {
        SessionContext.require(AppModule.TABLES);
        DiningTable table = require(tableId);
        if (DiningTable.AVAILABLE.equals(status)) {
            closeTable(tableId);
            return;
        } else if (DiningTable.RESERVED.equals(status) || DiningTable.CLEANING.equals(status)) {
            tableDao.updateStatus(tableId, status, table.getCurrentOrderId());
        } else {
            tableDao.updateStatus(tableId, status, table.getCurrentOrderId());
        }
        AppEvents.publish(AppEvents.TABLE_CHANGED);
    }

    public void closeTable(int tableId) {
        SessionContext.require(AppModule.TABLES);
        DiningTable table = require(tableId);
        if (table.getCurrentOrderId() != null) {
            RestaurantOrder order = orderDao.findById(table.getCurrentOrderId()).orElse(null);
            if (order != null && order.isOpen() && !"Paid".equalsIgnoreCase(order.getPaymentStatus())) {
                throw new ValidationException("Complete or cancel the open order before closing this table.");
            }
        }
        tableDao.clearOrder(tableId);
        AppEvents.publish(AppEvents.TABLE_CHANGED);
    }

    public void assignOrder(int tableId, int orderId) {
        tableDao.updateStatus(tableId, DiningTable.OCCUPIED, orderId);
        AppEvents.publish(AppEvents.TABLE_CHANGED);
    }

    public void moveOrder(int fromTableId, int toTableId) {
        SessionContext.require(AppModule.TABLES);
        DiningTable from = require(fromTableId);
        DiningTable to = require(toTableId);
        if (from.getCurrentOrderId() == null) {
            throw new ValidationException("The source table has no order to move.");
        }
        if (to.getCurrentOrderId() != null) {
            throw new ValidationException("The destination table already has an order. Merge instead.");
        }
        int orderId = from.getCurrentOrderId();
        RestaurantOrder order = orderDao.findById(orderId)
                .orElseThrow(() -> new ValidationException("Order was not found."));
        order.setTableId(toTableId);
        orderDao.updateTotalsAndMeta(order);
        tableDao.clearOrder(fromTableId);
        tableDao.updateStatus(toTableId, DiningTable.OCCUPIED, orderId);
        AppEvents.publish(AppEvents.TABLE_CHANGED);
        AppEvents.publish(AppEvents.ORDER_CHANGED);
    }

    public void mergeTables(int sourceTableId, int targetTableId) {
        SessionContext.require(AppModule.TABLES);
        DiningTable source = require(sourceTableId);
        DiningTable target = require(targetTableId);
        if (source.getCurrentOrderId() == null || target.getCurrentOrderId() == null) {
            throw new ValidationException("Both tables must have open orders to merge.");
        }
        if (source.getCurrentOrderId().equals(target.getCurrentOrderId())) {
            throw new ValidationException("Those tables already share the same order.");
        }
        RestaurantOrder sourceOrder = orderDao.findById(source.getCurrentOrderId())
                .orElseThrow(() -> new ValidationException("Source order was not found."));
        RestaurantOrder targetOrder = orderDao.findById(target.getCurrentOrderId())
                .orElseThrow(() -> new ValidationException("Target order was not found."));
        if (!sourceOrder.isOpen() || !targetOrder.isOpen()) {
            throw new ValidationException("Only open orders can be merged.");
        }
        targetOrder.getItems().addAll(sourceOrder.getItems());
        java.math.BigDecimal subtotal = Money.ZERO;
        for (var item : targetOrder.getItems()) {
            subtotal = Money.add(subtotal, item.getLineTotal());
        }
        java.math.BigDecimal tax = OrderCalculator.taxAmount(subtotal, SettingsCache.taxRate());
        java.math.BigDecimal discount = OrderCalculator.discountAmount(subtotal,
                targetOrder.getDiscountValue() == null ? Money.ZERO : targetOrder.getDiscountValue(),
                targetOrder.isDiscountIsPercent());
        targetOrder.setSubtotal(subtotal);
        targetOrder.setTaxAmount(tax);
        targetOrder.setDiscountAmount(discount);
        targetOrder.setTotalAmount(OrderCalculator.grandTotal(subtotal, tax, discount));
        orderDao.replaceItems(targetOrder.getOrderId(), targetOrder.getItems());
        orderDao.updateTotalsAndMeta(targetOrder);
        sourceOrder.setOrderStatus(RestaurantOrder.CANCELLED);
        sourceOrder.setNotes((sourceOrder.getNotes() == null ? "" : sourceOrder.getNotes() + " ")
                + "Merged into " + targetOrder.getOrderNumber());
        orderDao.updateTotalsAndMeta(sourceOrder);
        tableDao.clearOrder(sourceTableId);
        AppEvents.publish(AppEvents.TABLE_CHANGED);
        AppEvents.publish(AppEvents.ORDER_CHANGED);
    }
}
