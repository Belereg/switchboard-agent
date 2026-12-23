package com.switchboardagent.springai;

import com.switchboardagent.common.AgentDefinition;
import com.switchboardagent.common.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

import static org.assertj.core.api.Assertions.assertThat;

class OrderToolsTest {

    @Test
    void toolIsExposedWithGeneratedSchemaAndCallable() {
        ToolCallback[] callbacks = ToolCallbacks.from(new OrderTools(new OrderService()));

        assertThat(callbacks).hasSize(1);
        ToolCallback tool = callbacks[0];
        assertThat(tool.getToolDefinition().name()).isEqualTo("get_order_status");
        assertThat(tool.getToolDefinition().inputSchema()).contains("\"" + AgentDefinition.ORDER_ID_PARAM + "\"");
        assertThat(tool.call("{\"orderId\": \"1042\"}")).contains("Shipped, arriving on December 3");
    }
}
