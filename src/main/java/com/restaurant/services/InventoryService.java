package com.restaurant.services;

import com.restaurant.config.SettingsCache;
import com.restaurant.dao.InventoryDao;
import com.restaurant.models.InventoryItem;
import com.restaurant.models.InventoryTransaction;
import com.restaurant.models.OrderItem;
import com.restaurant.models.RecipeComponent;
import com.restaurant.security.AppModule;
import com.restaurant.security.SessionContext;
import com.restaurant.utils.AppEvents;
import com.restaurant.utils.AppLogger;
import com.restaurant.utils.Money;
import com.restaurant.utils.ValidationException;
import com.restaurant.utils.Validators;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class InventoryService {
    private final InventoryDao inventoryDao = new InventoryDao();

    public List<InventoryItem> search(String term, boolean lowStockOnly) {
        return inventoryDao.search(term, lowStockOnly);
    }

    public List<InventoryItem> lowStock() {
        return inventoryDao.search(null, true);
    }

    public int save(InventoryItem item) {
        SessionContext.require(AppModule.INVENTORY);
        if (item.isAllowNegative() && !SessionContext.getRole().isAdmin()) {
            throw new ValidationException("Only an administrator can allow negative stock.");
        }
        Validators.requireText(item.getIngredientName(), "Ingredient name");
        Validators.requirePositive(item.getCurrentQuantity(), "Current quantity");
        Validators.requirePositive(item.getMinimumStock(), "Minimum stock");
        Validators.requirePositive(item.getCostPerUnit() == null ? BigDecimal.ZERO : item.getCostPerUnit(), "Cost per unit");
        int id;
        if (item.getInventoryId() == 0) {
            id = inventoryDao.insert(item);
        } else {
            inventoryDao.update(item);
            id = item.getInventoryId();
        }
        AppEvents.publish(AppEvents.INVENTORY_CHANGED);
        return id;
    }

    public void delete(int id) {
        SessionContext.require(AppModule.INVENTORY);
        inventoryDao.delete(id);
        AppEvents.publish(AppEvents.INVENTORY_CHANGED);
    }

    public void addStock(int inventoryId, BigDecimal qty, String note) {
        SessionContext.require(AppModule.INVENTORY);
        Validators.requirePositive(qty, "Quantity");
        if (qty.compareTo(BigDecimal.ZERO) == 0) {
            throw new ValidationException("Quantity must be greater than zero.");
        }
        InventoryItem item = require(inventoryId);
        BigDecimal next = Money.add(item.getCurrentQuantity(), qty);
        inventoryDao.adjustQuantity(inventoryId, next);
        record(inventoryId, InventoryTransaction.IN, qty, "STOCK IN", note);
        AppEvents.publish(AppEvents.INVENTORY_CHANGED);
    }

    public void removeStock(int inventoryId, BigDecimal qty, String note) {
        SessionContext.require(AppModule.INVENTORY);
        Validators.requirePositive(qty, "Quantity");
        if (qty.compareTo(BigDecimal.ZERO) == 0) {
            throw new ValidationException("Quantity must be greater than zero.");
        }
        InventoryItem item = require(inventoryId);
        BigDecimal next = Money.subtract(item.getCurrentQuantity(), qty);
        if (next.compareTo(BigDecimal.ZERO) < 0 && !item.isAllowNegative() && !SettingsCache.allowNegativeStock()) {
            throw new ValidationException(item.getIngredientName() + " cannot go below zero.");
        }
        inventoryDao.adjustQuantity(inventoryId, next);
        record(inventoryId, InventoryTransaction.OUT, qty, "STOCK OUT", note);
        AppEvents.publish(AppEvents.INVENTORY_CHANGED);
    }

    /**
     * Deducts recipe ingredients when an order is paid. Shortages are logged
     * rather than rolling back a completed sale.
     */
    public List<String> deductForOrder(String orderNumber, List<OrderItem> items) {
        List<String> warnings = new ArrayList<>();
        for (OrderItem line : items) {
            List<RecipeComponent> recipe = inventoryDao.findRecipe(line.getMenuItemId());
            for (RecipeComponent component : recipe) {
                BigDecimal used = Money.multiply(component.getQuantityUsed(), BigDecimal.valueOf(line.getQuantity()));
                InventoryItem stock = require(component.getInventoryId());
                BigDecimal next = Money.subtract(stock.getCurrentQuantity(), used);
                if (next.compareTo(BigDecimal.ZERO) < 0 && !stock.isAllowNegative() && !SettingsCache.allowNegativeStock()) {
                    warnings.add(stock.getIngredientName() + " is short after order " + orderNumber
                            + ". Needed " + used + " " + stock.getUnitName() + ", had "
                            + stock.getCurrentQuantity() + ".");
                    next = Money.ZERO;
                }
                inventoryDao.adjustQuantity(stock.getInventoryId(), next);
                record(stock.getInventoryId(), InventoryTransaction.OUT, used, orderNumber,
                        "Recipe deduction for " + line.getItemName());
            }
        }
        if (!warnings.isEmpty()) {
            AppLogger.warn("Inventory shortages: " + String.join(" | ", warnings));
        }
        AppEvents.publish(AppEvents.INVENTORY_CHANGED);
        return warnings;
    }

    public List<InventoryTransaction> transactions(Integer inventoryId) {
        return inventoryDao.findTransactions(inventoryId);
    }

    public InventoryItem require(int id) {
        return inventoryDao.findById(id).orElseThrow(() -> new ValidationException("Inventory item was not found."));
    }

    private void record(int inventoryId, String type, BigDecimal qty, String ref, String details) {
        InventoryTransaction tx = new InventoryTransaction();
        tx.setInventoryId(inventoryId);
        tx.setTransactionType(type);
        tx.setQuantity(qty);
        tx.setReferenceNote(ref);
        tx.setDetails(details);
        tx.setUserId(SessionContext.isLoggedIn() ? SessionContext.getUserId() : null);
        inventoryDao.addTransaction(tx);
    }
}
