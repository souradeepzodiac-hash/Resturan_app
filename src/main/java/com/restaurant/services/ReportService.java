package com.restaurant.services;

import com.restaurant.dao.InventoryDao;
import com.restaurant.dao.OrderDao;
import com.restaurant.models.InventoryItem;
import com.restaurant.models.InventoryTransaction;
import com.restaurant.models.RestaurantOrder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportService {
    private final OrderDao orderDao = new OrderDao();
    private final InventoryDao inventoryDao = new InventoryDao();

    public record SalesSummary(BigDecimal total, int orders, List<Object[]> dailyRows) {
    }

    public record OrderSummary(int total, int completed, int cancelled, int pending) {
    }

    public SalesSummary sales(LocalDate from, LocalDate to) {
        List<Object[]> daily = orderDao.dailySales(from, to);
        BigDecimal total = BigDecimal.ZERO;
        int count = 0;
        for (Object[] row : daily) {
            total = total.add((BigDecimal) row[1]);
            count += (Integer) row[2];
        }
        return new SalesSummary(total, count, daily);
    }

    public OrderSummary orders(LocalDate from, LocalDate to) {
        int completed = orderDao.countByStatusBetween(RestaurantOrder.COMPLETED, from, to);
        int cancelled = orderDao.countByStatusBetween(RestaurantOrder.CANCELLED, from, to);
        int pending = orderDao.countByStatusBetween(RestaurantOrder.PENDING, from, to)
                + orderDao.countByStatusBetween(RestaurantOrder.PREPARING, from, to)
                + orderDao.countByStatusBetween(RestaurantOrder.READY, from, to);
        return new OrderSummary(completed + cancelled + pending, completed, cancelled, pending);
    }

    public List<Object[]> products(LocalDate from, LocalDate to, boolean least) {
        return least ? orderDao.leastSelling(from, to, 25) : orderDao.topSelling(from, to, 25);
    }

    public List<Object[]> payments(LocalDate from, LocalDate to) {
        return orderDao.paymentBreakdown(from, to);
    }

    public List<InventoryItem> inventory(boolean lowOnly) {
        return inventoryDao.search(null, lowOnly);
    }

    public List<InventoryTransaction> stockMovement() {
        return inventoryDao.findTransactions(null);
    }

    public Map<String, Object> cashierSalesToday() {
        LocalDate today = LocalDate.now();
        SalesSummary sales = sales(today, today);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("Today sales", sales.total());
        map.put("Today orders", sales.orders());
        map.put("Payments", payments(today, today));
        return map;
    }
}
