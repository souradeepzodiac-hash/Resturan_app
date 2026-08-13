package com.restaurant.services;

import com.restaurant.dao.CustomerDao;
import com.restaurant.dao.OrderDao;
import com.restaurant.models.Customer;
import com.restaurant.models.RestaurantOrder;
import com.restaurant.security.AppModule;
import com.restaurant.security.SessionContext;
import com.restaurant.utils.AppEvents;
import com.restaurant.utils.ValidationException;
import com.restaurant.utils.Validators;

import java.time.LocalDate;
import java.util.List;

public class CustomerService {
    private final CustomerDao customerDao = new CustomerDao();
    private final OrderDao orderDao = new OrderDao();

    public List<Customer> search(String term) {
        return customerDao.search(term);
    }

    public Customer require(int id) {
        return customerDao.findById(id).orElseThrow(() -> new ValidationException("Customer was not found."));
    }

    public int save(Customer customer) {
        SessionContext.require(AppModule.CUSTOMERS);
        Validators.requireText(customer.getFullName(), "Full name");
        Validators.requirePhone(customer.getPhone(), false);
        Validators.requireEmail(customer.getEmail(), false);
        if (customer.getRegistrationDate() == null) {
            customer.setRegistrationDate(LocalDate.now());
        }
        int id;
        if (customer.getCustomerId() == 0) {
            id = customerDao.insert(customer);
        } else {
            customerDao.update(customer);
            id = customer.getCustomerId();
        }
        AppEvents.publish(AppEvents.CUSTOMER_CHANGED);
        return id;
    }

    public void delete(int id) {
        SessionContext.require(AppModule.CUSTOMERS);
        require(id);
        for (Integer orderId : orderDao.findOrderIdsByCustomer(id)) {
            orderDao.deleteCompletely(orderId);
        }
        customerDao.delete(id);
        AppEvents.publish(AppEvents.CUSTOMER_CHANGED);
        AppEvents.publish(AppEvents.ORDER_CHANGED);
        AppEvents.publish(AppEvents.TABLE_CHANGED);
    }

    public void deleteAllCustomersAndSales() {
        SessionContext.require(AppModule.CUSTOMERS);
        orderDao.deleteAllSalesData();
        customerDao.deleteAll();
        AppEvents.publish(AppEvents.CUSTOMER_CHANGED);
        AppEvents.publish(AppEvents.ORDER_CHANGED);
        AppEvents.publish(AppEvents.TABLE_CHANGED);
    }

    public List<RestaurantOrder> orderHistory(int customerId) {
        return orderDao.search(null, null, null, null).stream()
                .filter(o -> o.getCustomerId() != null && o.getCustomerId() == customerId)
                .toList();
    }
}
