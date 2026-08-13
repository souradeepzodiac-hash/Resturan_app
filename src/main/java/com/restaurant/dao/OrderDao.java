package com.restaurant.dao;

import com.restaurant.database.DateTimes;
import com.restaurant.models.OrderItem;
import com.restaurant.models.Payment;
import com.restaurant.models.RestaurantOrder;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class OrderDao extends DaoSupport {

    public List<Integer> findOrderIdsByCustomer(int customerId) {
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(
                "SELECT OrderID FROM Orders WHERE CustomerID = ?")) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
            return ids;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void deleteCompletely(int orderId) {
        try (PreparedStatement pay = connection().prepareStatement("DELETE FROM Payments WHERE OrderID = ?");
             PreparedStatement items = connection().prepareStatement("DELETE FROM OrderItems WHERE OrderID = ?");
             PreparedStatement tables = connection().prepareStatement(
                     "UPDATE DiningTables SET CurrentOrderID = NULL, TableStatus = 'Available' WHERE CurrentOrderID = ?");
             PreparedStatement order = connection().prepareStatement("DELETE FROM Orders WHERE OrderID = ?")) {
            pay.setInt(1, orderId);
            pay.executeUpdate();
            items.setInt(1, orderId);
            items.executeUpdate();
            tables.setInt(1, orderId);
            tables.executeUpdate();
            order.setInt(1, orderId);
            order.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void deleteAllSalesData() {
        try (Statement st = connection().createStatement()) {
            st.executeUpdate("UPDATE DiningTables SET CurrentOrderID = NULL, TableStatus = 'Available'");
            st.executeUpdate("DELETE FROM Payments");
            st.executeUpdate("DELETE FROM OrderItems");
            st.executeUpdate("DELETE FROM Orders");
            st.executeUpdate("DELETE FROM Reservations");
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public int nextSequence() {
        try (PreparedStatement ps = connection().prepareStatement("SELECT MAX(OrderID) FROM Orders");
             ResultSet rs = ps.executeQuery()) {
            int max = rs.next() ? rs.getInt(1) : 0;
            return max + 1;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public int insert(RestaurantOrder order) {
        String sql = """
                INSERT INTO Orders (OrderNumber, OrderDate, TableID, EmployeeID, CustomerID, OrderType, OrderStatus,
                    PaymentStatus, Subtotal, TaxAmount, DiscountAmount, TotalAmount, DiscountIsPercent, DiscountValue, Notes)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, order.getOrderNumber());
            ps.setTimestamp(2, DateTimes.toTimestamp(order.getOrderDate() == null ? LocalDateTime.now() : order.getOrderDate()));
            setNullableInt(ps, 3, order.getTableId());
            ps.setInt(4, order.getEmployeeId());
            setNullableInt(ps, 5, order.getCustomerId());
            ps.setString(6, order.getOrderType());
            ps.setString(7, order.getOrderStatus());
            ps.setString(8, order.getPaymentStatus());
            ps.setDouble(9, nz(order.getSubtotal()));
            ps.setDouble(10, nz(order.getTaxAmount()));
            ps.setDouble(11, nz(order.getDiscountAmount()));
            ps.setDouble(12, nz(order.getTotalAmount()));
            ps.setBoolean(13, order.isDiscountIsPercent());
            ps.setDouble(14, nz(order.getDiscountValue()));
            ps.setString(15, order.getNotes());
            ps.executeUpdate();
            return generatedId(ps);
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void updateTotalsAndMeta(RestaurantOrder order) {
        String sql = """
                UPDATE Orders SET TableID=?, CustomerID=?, OrderType=?, OrderStatus=?, PaymentStatus=?,
                    Subtotal=?, TaxAmount=?, DiscountAmount=?, TotalAmount=?, DiscountIsPercent=?, DiscountValue=?, Notes=?
                WHERE OrderID=?
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            setNullableInt(ps, 1, order.getTableId());
            setNullableInt(ps, 2, order.getCustomerId());
            ps.setString(3, order.getOrderType());
            ps.setString(4, order.getOrderStatus());
            ps.setString(5, order.getPaymentStatus());
            ps.setDouble(6, nz(order.getSubtotal()));
            ps.setDouble(7, nz(order.getTaxAmount()));
            ps.setDouble(8, nz(order.getDiscountAmount()));
            ps.setDouble(9, nz(order.getTotalAmount()));
            ps.setBoolean(10, order.isDiscountIsPercent());
            ps.setDouble(11, nz(order.getDiscountValue()));
            ps.setString(12, order.getNotes());
            ps.setInt(13, order.getOrderId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void updateStatus(int orderId, String status) {
        try (PreparedStatement ps = connection().prepareStatement(
                "UPDATE Orders SET OrderStatus = ? WHERE OrderID = ?")) {
            ps.setString(1, status);
            ps.setInt(2, orderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void updatePaymentStatus(int orderId, String status) {
        try (PreparedStatement ps = connection().prepareStatement(
                "UPDATE Orders SET PaymentStatus = ? WHERE OrderID = ?")) {
            ps.setString(1, status);
            ps.setInt(2, orderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void replaceItems(int orderId, List<OrderItem> items) {
        try (PreparedStatement del = connection().prepareStatement("DELETE FROM OrderItems WHERE OrderID = ?")) {
            del.setInt(1, orderId);
            del.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
        String sql = """
                INSERT INTO OrderItems (OrderID, MenuItemID, Quantity, UnitPrice, LineTotal, SpecialInstructions, ItemStatus)
                VALUES (?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            for (OrderItem item : items) {
                ps.setInt(1, orderId);
                ps.setInt(2, item.getMenuItemId());
                ps.setInt(3, item.getQuantity());
                ps.setDouble(4, item.getUnitPrice().doubleValue());
                ps.setDouble(5, item.getLineTotal().doubleValue());
                ps.setString(6, item.getSpecialInstructions());
                ps.setString(7, item.getItemStatus() == null ? "Pending" : item.getItemStatus());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public void insertPayment(Payment payment) {
        String sql = """
                INSERT INTO Payments (OrderID, PaymentMethod, Amount, TenderedAmount, ChangeAmount, PaidAt, ReferenceNote)
                VALUES (?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setInt(1, payment.getOrderId());
            ps.setString(2, payment.getMethod());
            ps.setDouble(3, payment.getAmount().doubleValue());
            ps.setDouble(4, payment.getTenderedAmount() == null ? payment.getAmount().doubleValue()
                    : payment.getTenderedAmount().doubleValue());
            ps.setDouble(5, payment.getChangeAmount() == null ? 0 : payment.getChangeAmount().doubleValue());
            ps.setTimestamp(6, DateTimes.toTimestamp(payment.getPaidAt() == null ? LocalDateTime.now() : payment.getPaidAt()));
            ps.setString(7, payment.getReferenceNote());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public Optional<RestaurantOrder> findById(int orderId) {
        Optional<RestaurantOrder> order = findHeader(orderId);
        order.ifPresent(o -> {
            o.setItems(findItems(orderId));
            o.setPayments(findPayments(orderId));
        });
        return order;
    }

    public Optional<RestaurantOrder> findHeader(int orderId) {
        String sql = headerSelect() + " WHERE o.OrderID = ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapHeader(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<RestaurantOrder> search(String orderNumber, LocalDate from, LocalDate to, String status) {
        StringBuilder sql = new StringBuilder(headerSelect());
        sql.append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (orderNumber != null && !orderNumber.isBlank()) {
            sql.append(" AND (o.OrderNumber LIKE ? ESCAPE '!' OR e.FullName LIKE ? ESCAPE '!' OR c.FullName LIKE ? ESCAPE '!')");
            String like = containsPattern(orderNumber);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (from != null) {
            sql.append(" AND o.OrderDate >= ?");
            params.add(DateTimes.toTimestamp(from.atStartOfDay()));
        }
        if (to != null) {
            sql.append(" AND o.OrderDate < ?");
            params.add(DateTimes.toTimestamp(to.plusDays(1).atStartOfDay()));
        }
        if (status != null && !status.isBlank() && !"All".equalsIgnoreCase(status)) {
            sql.append(" AND o.OrderStatus = ?");
            params.add(status);
        }
        sql.append(" ORDER BY o.OrderDate DESC");
        List<RestaurantOrder> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapHeader(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<RestaurantOrder> findKitchenQueue() {
        String sql = headerSelect() + """
                 WHERE o.OrderStatus IN ('Pending','Preparing','Ready')
                 ORDER BY o.OrderDate
                """;
        List<RestaurantOrder> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                RestaurantOrder order = mapHeader(rs);
                order.setItems(findItems(order.getOrderId()));
                list.add(order);
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<OrderItem> findItems(int orderId) {
        String sql = """
                SELECT oi.*, m.ItemName
                FROM OrderItems oi INNER JOIN MenuItems m ON oi.MenuItemID = m.ItemID
                WHERE oi.OrderID = ?
                """;
        List<OrderItem> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem item = new OrderItem();
                    item.setOrderItemId(rs.getInt("OrderItemID"));
                    item.setOrderId(rs.getInt("OrderID"));
                    item.setMenuItemId(rs.getInt("MenuItemID"));
                    item.setItemName(rs.getString("ItemName"));
                    item.setQuantity(rs.getInt("Quantity"));
                    item.setUnitPrice(getMoney(rs, "UnitPrice"));
                    item.setLineTotal(getMoney(rs, "LineTotal"));
                    item.setSpecialInstructions(rs.getString("SpecialInstructions"));
                    item.setItemStatus(rs.getString("ItemStatus"));
                    list.add(item);
                }
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<Payment> findPayments(int orderId) {
        List<Payment> list = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(
                "SELECT * FROM Payments WHERE OrderID = ? ORDER BY PaidAt")) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Payment p = new Payment();
                    p.setPaymentId(rs.getInt("PaymentID"));
                    p.setOrderId(rs.getInt("OrderID"));
                    p.setMethod(rs.getString("PaymentMethod"));
                    p.setAmount(getMoney(rs, "Amount"));
                    p.setTenderedAmount(getMoney(rs, "TenderedAmount"));
                    p.setChangeAmount(getMoney(rs, "ChangeAmount"));
                    p.setPaidAt(DateTimes.toLocalDateTime(rs.getTimestamp("PaidAt")));
                    p.setReferenceNote(rs.getString("ReferenceNote"));
                    list.add(p);
                }
            }
            return list;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public BigDecimal sumSalesBetween(LocalDateTime from, LocalDateTime to) {
        String sql = """
                SELECT SUM(TotalAmount) FROM Orders
                WHERE PaymentStatus = 'Paid' AND OrderStatus <> 'Cancelled'
                  AND OrderDate >= ? AND OrderDate < ?
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setTimestamp(1, DateTimes.toTimestamp(from));
            ps.setTimestamp(2, DateTimes.toTimestamp(to));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? getMoney(rs, 1) : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public int countByStatusToday(String status, LocalDate day) {
        String sql = """
                SELECT COUNT(*) FROM Orders
                WHERE OrderStatus = ? AND OrderDate >= ? AND OrderDate < ?
                """;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setTimestamp(2, DateTimes.toTimestamp(day.atStartOfDay()));
            ps.setTimestamp(3, DateTimes.toTimestamp(day.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public int countToday(LocalDate day) {
        String sql = "SELECT COUNT(*) FROM Orders WHERE OrderDate >= ? AND OrderDate < ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setTimestamp(1, DateTimes.toTimestamp(day.atStartOfDay()));
            ps.setTimestamp(2, DateTimes.toTimestamp(day.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<Object[]> topSelling(LocalDate from, LocalDate to, int limit) {
        String sql = """
                SELECT m.ItemName, SUM(oi.Quantity) AS QtySold, SUM(oi.LineTotal) AS Revenue
                FROM (OrderItems oi INNER JOIN MenuItems m ON oi.MenuItemID = m.ItemID)
                INNER JOIN Orders o ON oi.OrderID = o.OrderID
                WHERE o.OrderStatus <> 'Cancelled' AND o.OrderDate >= ? AND o.OrderDate < ?
                GROUP BY m.ItemName
                ORDER BY SUM(oi.Quantity) DESC
                """;
        List<Object[]> rows = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setTimestamp(1, DateTimes.toTimestamp(from.atStartOfDay()));
            ps.setTimestamp(2, DateTimes.toTimestamp(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                int n = 0;
                while (rs.next() && n < limit) {
                    rows.add(new Object[]{rs.getString(1), rs.getInt(2), getMoney(rs, 3)});
                    n++;
                }
            }
            return rows;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<Object[]> leastSelling(LocalDate from, LocalDate to, int limit) {
        String sql = """
                SELECT m.ItemName, SUM(oi.Quantity) AS QtySold, SUM(oi.LineTotal) AS Revenue
                FROM (OrderItems oi INNER JOIN MenuItems m ON oi.MenuItemID = m.ItemID)
                INNER JOIN Orders o ON oi.OrderID = o.OrderID
                WHERE o.OrderStatus <> 'Cancelled' AND o.OrderDate >= ? AND o.OrderDate < ?
                GROUP BY m.ItemName
                ORDER BY SUM(oi.Quantity) ASC
                """;
        List<Object[]> rows = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setTimestamp(1, DateTimes.toTimestamp(from.atStartOfDay()));
            ps.setTimestamp(2, DateTimes.toTimestamp(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                int n = 0;
                while (rs.next() && n < limit) {
                    rows.add(new Object[]{rs.getString(1), rs.getInt(2), getMoney(rs, 3)});
                    n++;
                }
            }
            return rows;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<Object[]> dailySales(LocalDate from, LocalDate to) {
        String sql = """
                SELECT Year(OrderDate), Month(OrderDate), Day(OrderDate), SUM(TotalAmount), COUNT(OrderID)
                FROM Orders
                WHERE PaymentStatus = 'Paid' AND OrderStatus <> 'Cancelled'
                  AND OrderDate >= ? AND OrderDate < ?
                GROUP BY Year(OrderDate), Month(OrderDate), Day(OrderDate)
                ORDER BY Year(OrderDate), Month(OrderDate), Day(OrderDate)
                """;
        List<Object[]> rows = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setTimestamp(1, DateTimes.toTimestamp(from.atStartOfDay()));
            ps.setTimestamp(2, DateTimes.toTimestamp(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate day = LocalDate.of(rs.getInt(1), rs.getInt(2), rs.getInt(3));
                    rows.add(new Object[]{day, getMoney(rs, 4), rs.getInt(5)});
                }
            }
            return rows;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public List<Object[]> paymentBreakdown(LocalDate from, LocalDate to) {
        String sql = """
                SELECT p.PaymentMethod, SUM(p.Amount), COUNT(p.PaymentID)
                FROM Payments p INNER JOIN Orders o ON p.OrderID = o.OrderID
                WHERE o.OrderStatus <> 'Cancelled' AND p.PaidAt >= ? AND p.PaidAt < ?
                GROUP BY p.PaymentMethod
                """;
        List<Object[]> rows = new ArrayList<>();
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setTimestamp(1, DateTimes.toTimestamp(from.atStartOfDay()));
            ps.setTimestamp(2, DateTimes.toTimestamp(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{rs.getString(1), getMoney(rs, 2), rs.getInt(3)});
                }
            }
            return rows;
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    public int countByStatusBetween(String status, LocalDate from, LocalDate to) {
        try (PreparedStatement ps = connection().prepareStatement(
                "SELECT COUNT(*) FROM Orders WHERE OrderStatus = ? AND OrderDate >= ? AND OrderDate < ?")) {
            ps.setString(1, status);
            ps.setTimestamp(2, DateTimes.toTimestamp(from.atStartOfDay()));
            ps.setTimestamp(3, DateTimes.toTimestamp(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw wrap(e);
        }
    }

    private String headerSelect() {
        return """
                SELECT o.*, t.TableNumber, e.FullName AS EmployeeName, c.FullName AS CustomerName
                FROM ((Orders o LEFT JOIN DiningTables t ON o.TableID = t.TableID)
                LEFT JOIN Employees e ON o.EmployeeID = e.EmployeeID)
                LEFT JOIN Customers c ON o.CustomerID = c.CustomerID
                """;
    }

    private RestaurantOrder mapHeader(ResultSet rs) throws SQLException {
        RestaurantOrder o = new RestaurantOrder();
        o.setOrderId(rs.getInt("OrderID"));
        o.setOrderNumber(rs.getString("OrderNumber"));
        o.setOrderDate(DateTimes.toLocalDateTime(rs.getTimestamp("OrderDate")));
        o.setTableId(getNullableInt(rs, "TableID"));
        o.setTableNumber(rs.getString("TableNumber"));
        o.setEmployeeId(rs.getInt("EmployeeID"));
        o.setEmployeeName(rs.getString("EmployeeName"));
        o.setCustomerId(getNullableInt(rs, "CustomerID"));
        o.setCustomerName(rs.getString("CustomerName"));
        o.setOrderType(rs.getString("OrderType"));
        o.setOrderStatus(rs.getString("OrderStatus"));
        o.setPaymentStatus(rs.getString("PaymentStatus"));
        o.setSubtotal(getMoney(rs, "Subtotal"));
        o.setTaxAmount(getMoney(rs, "TaxAmount"));
        o.setDiscountAmount(getMoney(rs, "DiscountAmount"));
        o.setTotalAmount(getMoney(rs, "TotalAmount"));
        o.setDiscountIsPercent(rs.getBoolean("DiscountIsPercent"));
        o.setDiscountValue(getMoney(rs, "DiscountValue"));
        o.setNotes(rs.getString("Notes"));
        return o;
    }

    private BigDecimal getMoney(ResultSet rs, int index) throws SQLException {
        double value = rs.getDouble(index);
        if (rs.wasNull()) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private double nz(BigDecimal value) {
        return value == null ? 0 : value.doubleValue();
    }
}
