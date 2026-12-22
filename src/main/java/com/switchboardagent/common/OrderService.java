package com.switchboardagent.common;

import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class OrderService {

    private static final Map<String, String> ORDERS = Map.of(
            "1042", "Shipped, arriving on December 3",
            "1043", "Processing, not shipped yet",
            "1044", "Delivered on November 28"
    );

    public String getOrderStatus(String orderId) {
        return ORDERS.getOrDefault(orderId, "Order " + orderId + " not found");
    }
}
