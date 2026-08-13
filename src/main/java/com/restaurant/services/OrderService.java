package com.restaurant.services;

import com.restaurant.config.SettingsCache;
import com.restaurant.dao.MenuDao;
import com.restaurant.dao.OrderDao;
import com.restaurant.dao.TableDao;
import com.restaurant.models.DiningTable;
import com.restaurant.models.MenuItem;
import com.restaurant.models.OrderItem;
import com.restaurant.models.Payment;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.security.AppModule;
import com.restaurant.security.SessionContext;
import com.restaurant.utils.AppEvents;
import com.restaurant.utils.AppLogger;
import com.restaurant.utils.Money;
import com.restaurant.utils.OrderCalculator;
import com.restaurant.utils.ValidationException;
import com.restaurant.utils.Validators;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OrderService {
    private final OrderDao orderDao = new OrderDao();
    private final MenuDao menuDao = new MenuDao();
    private final TableDao tableDao = new TableDao();
    private final InventoryService inventoryService = new InventoryService();
    private final CustomerService customerService = new CustomerService();

    public RestaurantOrder createDraft(String orderType, Integer tableId, Integer customerId) {
        RestaurantOrder order = new RestaurantOrder();
        order.setOrderNumber(nextOrderNumber());
        order.setOrderDate(LocalDateTime.now());
        order.setOrderType(orderType == null ? RestaurantOrder.DINE_IN : orderType);
        order.setTableId(tableId);
        order.setCustomerId(customerId);
        order.setEmployeeId(SessionContext.getEmployeeId());
        order.setEmployeeName(SessionContext.getDisplayName());
        order.setOrderStatus(RestaurantOrder.PENDING);
        order.setPaymentStatus(RestaurantOrder.PAYMENT_UNPAID);
        order.setItems(new ArrayList<>());
        order.setSubtotal(Money.ZERO);
        order.setTaxAmount(Money.ZERO);
        order.setDiscountAmount(Money.ZERO);
        order.setDiscountValue(Money.ZERO);
        order.setTotalAmount(Money.ZERO);
        recalculate(order);
        return order;
    }

    public void addItem(RestaurantOrder order, int menuItemId, int quantity, String instructions) {
        Validators.requireQuantityPositive(quantity, "Quantity");
        MenuItem menuItem = menuDao.findById(menuItemId)
                .orElseThrow(() -> new ValidationException("Menu item was not found."));
        if (!menuItem.isAvailable() || !menuItem.isActive()) {
            throw new ValidationException(menuItem.getItemName() + " is not available.");
        }
        for (OrderItem existing : order.getItems()) {
            if (existing.getMenuItemId() == menuItemId
                    && sameText(existing.getSpecialInstructions(), instructions)) {
                existing.setQuantity(existing.getQuantity() + quantity);
                existing.setLineTotal(OrderCalculator.lineTotal(existing.getUnitPrice(), existing.getQuantity()));
                recalculate(order);
                return;
            }
        }
        OrderItem line = new OrderItem();
        line.setMenuItemId(menuItem.getItemId());
        line.setItemName(menuItem.getItemName());
        line.setQuantity(quantity);
        line.setUnitPrice(menuItem.getPrice());
        line.setLineTotal(OrderCalculator.lineTotal(menuItem.getPrice(), quantity));
        line.setSpecialInstructions(instructions);
        line.setItemStatus(RestaurantOrder.PENDING);
        order.getItems().add(line);
        recalculate(order);
    }

    public void changeQuantity(RestaurantOrder order, int index, int quantity) {
        requireLine(order, index);
        Validators.requireQuantityPositive(quantity, "Quantity");
        order.getItems().get(index).setQuantity(quantity);
        OrderItem line = order.getItems().get(index);
        line.setLineTotal(OrderCalculator.lineTotal(line.getUnitPrice(), quantity));
        recalculate(order);
    }

    public void removeItem(RestaurantOrder order, int index) {
        requireLine(order, index);
        order.getItems().remove(index);
        recalculate(order);
    }

    public void applyDiscount(RestaurantOrder order, BigDecimal value, boolean percent) {
        order.setDiscountValue(value == null ? Money.ZERO : value);
        order.setDiscountIsPercent(percent);
        recalculate(order);
    }

    public void recalculate(RestaurantOrder order) {
        BigDecimal subtotal = Money.ZERO;
        for (OrderItem item : order.getItems()) {
            item.setLineTotal(OrderCalculator.lineTotal(item.getUnitPrice(), item.getQuantity()));
            subtotal = Money.add(subtotal, item.getLineTotal());
        }
        BigDecimal tax = OrderCalculator.taxAmount(subtotal, SettingsCache.taxRate());
        BigDecimal discount = OrderCalculator.discountAmount(subtotal,
                order.getDiscountValue() == null ? Money.ZERO : order.getDiscountValue(),
                order.isDiscountIsPercent());
        order.setSubtotal(subtotal);
        order.setTaxAmount(tax);
        order.setDiscountAmount(discount);
        order.setTotalAmount(OrderCalculator.grandTotal(subtotal, tax, discount));
    }

    public RestaurantOrder sendToKitchen(RestaurantOrder order) {
        requireFloorAccess();
        if (order.getItems().isEmpty()) {
            throw new ValidationException("Add at least one item before sending the order to the kitchen.");
        }
        if (RestaurantOrder.CANCELLED.equals(order.getOrderStatus())
                || RestaurantOrder.COMPLETED.equals(order.getOrderStatus())
                || RestaurantOrder.PAYMENT_PAID.equals(order.getPaymentStatus())) {
            throw new ValidationException("This order can no longer be sent to the kitchen.");
        }
        if (RestaurantOrder.DINE_IN.equals(order.getOrderType()) && order.getTableId() == null) {
            throw new ValidationException("Select a table for dine-in orders.");
        }
        if (order.getTableId() != null) {
            tableDao.findById(order.getTableId()).ifPresent(table -> {
                if (table.getCurrentOrderId() != null && table.getCurrentOrderId() != order.getOrderId()) {
                    throw new ValidationException("Table " + table.getTableNumber()
                            + " already has an open order. Choose another table or merge.");
                }
            });
        }
        recalculate(order);
        if (order.getEmployeeId() == 0) {
            order.setEmployeeId(SessionContext.getEmployeeId());
        }
        boolean isNew = order.getOrderId() == 0;
        if (isNew) {
            int id = orderDao.insert(order);
            order.setOrderId(id);
        } else {
            orderDao.updateTotalsAndMeta(order);
        }
        orderDao.replaceItems(order.getOrderId(), order.getItems());
        if (order.getTableId() != null) {
            tableDao.updateStatus(order.getTableId(), DiningTable.OCCUPIED, order.getOrderId());
        }
        AppEvents.publish(AppEvents.ORDER_CHANGED, order.getOrderId());
        AppEvents.publish(AppEvents.TABLE_CHANGED);
        AppLogger.info("Order sent to kitchen: " + order.getOrderNumber());
        return orderDao.findById(order.getOrderId()).orElse(order);
    }

    public RestaurantOrder completeWithPayment(int orderId, String method, BigDecimal tendered, String reference) {
        requireFloorAccess();
        RestaurantOrder order = require(orderId);
        if (RestaurantOrder.CANCELLED.equals(order.getOrderStatus())) {
            throw new ValidationException("A cancelled order cannot be completed.");
        }
        if (RestaurantOrder.PAYMENT_PAID.equals(order.getPaymentStatus())
                || RestaurantOrder.COMPLETED.equals(order.getOrderStatus())) {
            throw new ValidationException("This order has already been paid.");
        }
        if (order.getItems().isEmpty()) {
            throw new ValidationException("The order has no items.");
        }
        recalculate(order);
        if (order.getTotalAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Order total is invalid.");
        }
        Validators.requireText(method, "Payment method");
        if (!Payment.CASH.equalsIgnoreCase(method)
                && !Payment.CARD.equalsIgnoreCase(method)
                && !Payment.OTHER.equalsIgnoreCase(method)) {
            throw new ValidationException("Select Cash, Card or Other.");
        }
        if (reference != null && reference.length() > 120) {
            throw new ValidationException("Payment reference is too long.");
        }
        BigDecimal amount = order.getTotalAmount();
        BigDecimal paid = tendered == null ? amount : tendered;
        BigDecimal change = Payment.CASH.equalsIgnoreCase(method)
                ? OrderCalculator.changeDue(paid, amount)
                : Money.ZERO;
        if (!Payment.CASH.equalsIgnoreCase(method) && paid.compareTo(amount) < 0) {
            throw new ValidationException("Orders cannot be completed without full payment.");
        }

        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setMethod(method);
        payment.setAmount(amount);
        payment.setTenderedAmount(paid);
        payment.setChangeAmount(change);
        payment.setPaidAt(LocalDateTime.now());
        payment.setReferenceNote(reference);
        orderDao.insertPayment(payment);

        order.setPaymentStatus(RestaurantOrder.PAYMENT_PAID);
        order.setOrderStatus(RestaurantOrder.COMPLETED);
        orderDao.updateTotalsAndMeta(order);

        if (order.getTableId() != null) {
            tableDao.updateStatus(order.getTableId(), DiningTable.CLEANING, null);
        }
        if (order.getCustomerId() != null) {
            customerService.require(order.getCustomerId());
            new com.restaurant.dao.CustomerDao().addSpending(order.getCustomerId(), order.getTotalAmount());
        }
        List<String> shortages = inventoryService.deductForOrder(order.getOrderNumber(), order.getItems());
        if (!shortages.isEmpty()) {
            AppLogger.warn("Completed " + order.getOrderNumber() + " with stock warnings");
        }
        AppEvents.publish(AppEvents.ORDER_CHANGED, orderId);
        AppEvents.publish(AppEvents.TABLE_CHANGED);
        AppEvents.publish(AppEvents.INVENTORY_CHANGED);
        return orderDao.findById(orderId).orElse(order);
    }

    public void deletePermanently(int orderId) {
        requireFloorAccess();
        require(orderId);
        orderDao.deleteCompletely(orderId);
        AppEvents.publish(AppEvents.ORDER_CHANGED, orderId);
        AppEvents.publish(AppEvents.TABLE_CHANGED);
        AppEvents.publish(AppEvents.CUSTOMER_CHANGED);
    }

    public void cancel(int orderId, String reason) {
        requireFloorAccess();
        RestaurantOrder order = require(orderId);
        if (RestaurantOrder.COMPLETED.equals(order.getOrderStatus())) {
            throw new ValidationException("Completed orders cannot be cancelled.");
        }
        order.setOrderStatus(RestaurantOrder.CANCELLED);
        order.setNotes((order.getNotes() == null ? "" : order.getNotes() + " ") + "Cancelled: " + reason);
        orderDao.updateTotalsAndMeta(order);
        if (order.getTableId() != null) {
            tableDao.updateStatus(order.getTableId(), DiningTable.AVAILABLE, null);
        }
        AppEvents.publish(AppEvents.ORDER_CHANGED, orderId);
        AppEvents.publish(AppEvents.TABLE_CHANGED);
    }

    public void advanceKitchenStatus(int orderId) {
        RestaurantOrder order = require(orderId);
        String next = switch (order.getOrderStatus()) {
            case RestaurantOrder.PENDING -> RestaurantOrder.PREPARING;
            case RestaurantOrder.PREPARING -> RestaurantOrder.READY;
            case RestaurantOrder.READY -> RestaurantOrder.READY;
            default -> throw new ValidationException("This order is no longer in the kitchen queue.");
        };
        orderDao.updateStatus(orderId, next);
        AppEvents.publish(AppEvents.ORDER_CHANGED, orderId);
    }

    public void setKitchenStatus(int orderId, String status) {
        if (!SessionContext.canAccess(AppModule.KITCHEN) && !SessionContext.canAccess(AppModule.POS)) {
            SessionContext.require(AppModule.KITCHEN);
        }
        if (!List.of(RestaurantOrder.PENDING, RestaurantOrder.PREPARING, RestaurantOrder.READY,
                RestaurantOrder.COMPLETED).contains(status)) {
            throw new ValidationException("Invalid kitchen status.");
        }
        RestaurantOrder order = require(orderId);
        if (RestaurantOrder.CANCELLED.equals(order.getOrderStatus())) {
            throw new ValidationException("A cancelled order cannot be updated.");
        }
        if (RestaurantOrder.COMPLETED.equals(status) && !RestaurantOrder.PAYMENT_PAID.equals(order.getPaymentStatus())) {
            orderDao.updateStatus(orderId, RestaurantOrder.READY);
        } else {
            orderDao.updateStatus(orderId, status);
        }
        AppEvents.publish(AppEvents.ORDER_CHANGED, orderId);
    }

    public RestaurantOrder require(int orderId) {
        return orderDao.findById(orderId).orElseThrow(() -> new ValidationException("Order was not found."));
    }

    public List<RestaurantOrder> search(String term, LocalDate from, LocalDate to, String status) {
        return orderDao.search(term, from, to, status);
    }

    public List<RestaurantOrder> kitchenQueue() {
        return orderDao.findKitchenQueue();
    }

    public String nextOrderNumber() {
        return String.format("ORD-%06d", orderDao.nextSequence() + 100);
    }

    private void requireFloorAccess() {
        if (!SessionContext.canAccess(AppModule.POS) && !SessionContext.canAccess(AppModule.ORDERS)) {
            SessionContext.require(AppModule.POS);
        }
    }

    private void requireLine(RestaurantOrder order, int index) {
        if (order == null || index < 0 || index >= order.getItems().size()) {
            throw new ValidationException("Select an item on the ticket first.");
        }
    }

    private boolean sameText(String a, String b) {
        String left = a == null ? "" : a.trim();
        String right = b == null ? "" : b.trim();
        return left.equalsIgnoreCase(right);
    }
}
