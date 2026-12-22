package com.switchboardagent.manual;

import com.switchboardagent.common.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderSupportAgentTest {

    private static final String TOOL_USE_RESPONSE = """
            {
              "stop_reason": "tool_use",
              "content": [
                {"type": "tool_use", "id": "toolu_1", "name": "get_order_status", "input": {"order_id": "1042"}}
              ]
            }
            """;

    private static final String END_TURN_RESPONSE = """
            {
              "stop_reason": "end_turn",
              "content": [
                {"type": "text", "text": "Order 1042 is shipped and arrives on December 3."}
              ]
            }
            """;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private AnthropicClient anthropicClient;
    private OrderSupportAgent agent;

    @BeforeEach
    void setUp() {
        anthropicClient = mock(AnthropicClient.class);
        agent = new OrderSupportAgent(anthropicClient, new OrderService(), jsonMapper, "test-model");
    }

    @Test
    void runToolDispatchesByName() {
        ObjectNode known = agent.runTool(toolUse("get_order_status", "{\"order_id\": \"1042\"}"));
        assertThat(known.path("tool_use_id").asString()).isEqualTo("toolu_1");
        assertThat(known.path("content").asString()).isEqualTo("Shipped, arriving on December 3");
        assertThat(known.has("is_error")).isFalse();

        ObjectNode unknown = agent.runTool(toolUse("cancel_order", "{\"order_id\": \"1042\"}"));
        assertThat(unknown.path("content").asString()).isEqualTo("Unknown tool: cancel_order");
        assertThat(unknown.path("is_error").asBoolean()).isTrue();

        ObjectNode badArgs = agent.runTool(toolUse("get_order_status", "{\"order_id\": 1042}"));
        assertThat(badArgs.path("is_error").asBoolean()).isTrue();
    }

    @Test
    void loopSendsToolResultBackAndReturnsFinalText() {
        when(anthropicClient.createMessage(anyString()))
                .thenReturn(TOOL_USE_RESPONSE)
                .thenReturn(END_TURN_RESPONSE);

        String answer = agent.chat("Where is order 1042?");

        assertThat(answer).isEqualTo("Order 1042 is shipped and arrives on December 3.");

        ArgumentCaptor<String> requests = ArgumentCaptor.forClass(String.class);
        verify(anthropicClient, times(2)).createMessage(requests.capture());
        JsonNode lastMessage = jsonMapper.readTree(requests.getAllValues().get(1)).path("messages").get(2);
        assertThat(lastMessage.path("role").asString()).isEqualTo("user");
        JsonNode toolResult = lastMessage.path("content").get(0);
        assertThat(toolResult.path("type").asString()).isEqualTo("tool_result");
        assertThat(toolResult.path("tool_use_id").asString()).isEqualTo("toolu_1");
        assertThat(toolResult.path("content").asString()).isEqualTo("Shipped, arriving on December 3");
    }

    @Test
    void loopStopsAtMaxIterations() {
        when(anthropicClient.createMessage(anyString())).thenReturn(TOOL_USE_RESPONSE);

        assertThatThrownBy(() -> agent.chat("Where is order 1042?"))
                .isInstanceOf(AgentLoopLimitException.class)
                .hasMessageContaining("did not finish");

        verify(anthropicClient, times(OrderSupportAgent.MAX_ITERATIONS)).createMessage(anyString());
    }

    private JsonNode toolUse(String name, String inputJson) {
        ObjectNode block = jsonMapper.createObjectNode()
                .put("type", "tool_use")
                .put("id", "toolu_1")
                .put("name", name);
        block.set("input", jsonMapper.readTree(inputJson));
        return block;
    }
}
