package com.switchboardagent.springai;

import java.util.List;

public record OrderStatusAnswer(List<OrderStatus> orders, String message) {

    public record OrderStatus(String orderId, String status) {
    }
}
