package com.switchboardagent.manual;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class OrderStatusTool {

    public static final String NAME = "get_order_status";

    private static final Map<String, String> ORDERS = Map.of(
            "1042", "Shipped, arriving on December 3",
            "1043", "Processing, not shipped yet",
            "1044", "Delivered on November 28"
    );

    public String getOrderStatus(String orderId) {
        return ORDERS.getOrDefault(orderId, "Order " + orderId + " not found");
    }
}
