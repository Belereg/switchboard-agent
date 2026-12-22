package com.switchboardagent.springai;

import com.switchboardagent.common.AgentDefinition;
import com.switchboardagent.common.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OrderTools {

    private final OrderService orderService;

    public OrderTools(OrderService orderService) {
        this.orderService = orderService;
    }

    @Tool(name = AgentDefinition.ORDER_STATUS_TOOL_NAME, description = AgentDefinition.ORDER_STATUS_TOOL_DESCRIPTION)
    public String getOrderStatus(@ToolParam(description = AgentDefinition.ORDER_ID_DESCRIPTION) String orderId) {
        log.info("Running tool {} with orderId {}", AgentDefinition.ORDER_STATUS_TOOL_NAME, orderId);
        return orderService.getOrderStatus(orderId);
    }
}
