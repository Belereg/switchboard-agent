package com.switchboardagent.common;

public final class AgentDefinition {

    public static final String SYSTEM_PROMPT = """
            You are an order-support agent for an online shop.
            You help customers with questions about their orders.
            Answer briefly and politely.
            """;

    public static final String ORDER_STATUS_TOOL_NAME = "get_order_status";
    public static final String ORDER_STATUS_TOOL_DESCRIPTION = "Get the current status of a customer's order by its order ID.";
    public static final String ORDER_ID_PARAM = "orderId";
    public static final String ORDER_ID_DESCRIPTION = "The order ID, e.g. 1042";

    private AgentDefinition() {
    }
}
