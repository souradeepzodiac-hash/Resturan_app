package com.restaurant.services;

import com.restaurant.dao.InventoryDao;
import com.restaurant.dao.OrderDao;
import com.restaurant.dao.TableDao;
import com.restaurant.models.DiningTable;
import com.restaurant.models.InventoryItem;
import com.restaurant.models.RestaurantOrder;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class DashboardService {
    private final OrderDao orderDao = new OrderDao();
    private final TableDao tableDao = new TableDao();
    private final InventoryDao inventoryDao = new InventoryDao();

    public record Snapshot(
            BigDecimal todaySales,
            int todayOrders,
            int pending,
            int completed,
            int cancelled,
            int occupiedTables,
            int availableTables,
            List<InventoryItem> lowStock,
            List<Object[]> bestSellers,
            List<Object[]> dailySales,
            List<Object[]> weeklySales,
            List<Object[]> monthlySales
    ) {
    }

    public Snapshot load() {
        LocalDate today = LocalDate.now();
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();
        BigDecimal sales = orderDao.sumSalesBetween(start, end);
        int orders = orderDao.countToday(today);
        int pending = orderDao.countByStatusToday(RestaurantOrder.PENDING, today)
                + orderDao.countByStatusToday(RestaurantOrder.PREPARING, today)
                + orderDao.countByStatusToday(RestaurantOrder.READY, today);
        int completed = orderDao.countByStatusToday(RestaurantOrder.COMPLETED, today);
        int cancelled = orderDao.countByStatusToday(RestaurantOrder.CANCELLED, today);
        int occupied = tableDao.countByStatus(DiningTable.OCCUPIED);
        int available = tableDao.countByStatus(DiningTable.AVAILABLE);
        List<InventoryItem> low = inventoryDao.search(null, true);
        List<Object[]> best = orderDao.topSelling(today.minusDays(30), today, 6);
        List<Object[]> daily = orderDao.dailySales(today.minusDays(6), today);
        List<Object[]> weekly = orderDao.dailySales(today.with(DayOfWeek.MONDAY), today);
        List<Object[]> monthly = orderDao.dailySales(today.withDayOfMonth(1), today);
        return new Snapshot(sales, orders, pending, completed, cancelled, occupied, available,
                low, best, daily, weekly, monthly);
    }
}
