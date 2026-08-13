package com.restaurant.utils;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Lightweight event bus so the dashboard and other screens refresh
 * when orders, tables or inventory change.
 */
public final class AppEvents {
    public static final String ORDER_CHANGED = "order.changed";
    public static final String TABLE_CHANGED = "table.changed";
    public static final String INVENTORY_CHANGED = "inventory.changed";
    public static final String MENU_CHANGED = "menu.changed";
    public static final String CUSTOMER_CHANGED = "customer.changed";
    public static final String SETTINGS_CHANGED = "settings.changed";
    public static final String EMPLOYEE_CHANGED = "employee.changed";

    private static final Map<String, List<Consumer<Object>>> LISTENERS = new ConcurrentHashMap<>();

    private AppEvents() {
    }

    public static void subscribe(String event, Consumer<Object> listener) {
        LISTENERS.computeIfAbsent(event, k -> new CopyOnWriteArrayList<>()).add(listener);
    }

    public static void unsubscribe(String event, Consumer<Object> listener) {
        List<Consumer<Object>> list = LISTENERS.get(event);
        if (list != null) {
            list.remove(listener);
        }
    }

    public static void publish(String event) {
        publish(event, null);
    }

    public static void publish(String event, Object payload) {
        List<Consumer<Object>> list = LISTENERS.get(event);
        if (list == null) {
            return;
        }
        Runnable notify = () -> {
            for (Consumer<Object> listener : list) {
                try {
                    listener.accept(payload);
                } catch (Exception ex) {
                    AppLogger.error("Event listener failed for " + event, ex);
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            notify.run();
        } else {
            SwingUtilities.invokeLater(notify);
        }
    }
}
