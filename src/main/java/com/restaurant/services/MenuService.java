package com.restaurant.services;

import com.restaurant.dao.MenuDao;
import com.restaurant.models.MenuCategory;
import com.restaurant.models.MenuItem;
import com.restaurant.security.AppModule;
import com.restaurant.security.SessionContext;
import com.restaurant.utils.AppEvents;
import com.restaurant.utils.ValidationException;
import com.restaurant.utils.Validators;

import java.util.List;

public class MenuService {
    private final MenuDao menuDao = new MenuDao();

    public List<MenuCategory> categories(boolean activeOnly) {
        return menuDao.findCategories(activeOnly);
    }

    public List<MenuItem> search(String term, Integer categoryId, boolean availableOnly) {
        return menuDao.search(term, categoryId, availableOnly);
    }

    public MenuItem require(int id) {
        return menuDao.findById(id).orElseThrow(() -> new ValidationException("Menu item was not found."));
    }

    public int save(MenuItem item) {
        SessionContext.require(AppModule.MENU);
        Validators.requireText(item.getItemCode(), "Item ID");
        Validators.requireText(item.getItemName(), "Item name");
        Validators.requirePositive(item.getPrice(), "Price");
        Validators.requirePositive(item.getCostPrice() == null ? java.math.BigDecimal.ZERO : item.getCostPrice(), "Cost price");
        if (item.getCategoryId() <= 0) {
            throw new ValidationException("Select a category.");
        }
        Integer exclude = item.getItemId() > 0 ? item.getItemId() : null;
        if (menuDao.itemCodeExists(item.getItemCode().trim(), exclude)) {
            throw new ValidationException("A menu item with this ID already exists.");
        }
        item.setItemCode(item.getItemCode().trim());
        item.setItemName(item.getItemName().trim());
        item.setActive(true);
        int id;
        if (item.getItemId() == 0) {
            id = menuDao.insert(item);
        } else {
            menuDao.update(item);
            id = item.getItemId();
        }
        AppEvents.publish(AppEvents.MENU_CHANGED);
        return id;
    }

    public void setAvailable(int itemId, boolean available) {
        SessionContext.require(AppModule.MENU);
        menuDao.setAvailable(itemId, available);
        AppEvents.publish(AppEvents.MENU_CHANGED);
    }

    public void delete(int itemId) {
        SessionContext.require(AppModule.MENU);
        menuDao.softDelete(itemId);
        AppEvents.publish(AppEvents.MENU_CHANGED);
    }
}
