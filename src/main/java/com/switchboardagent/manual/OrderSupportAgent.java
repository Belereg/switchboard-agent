package com.switchboardagent.manual;

import com.switchboardagent.common.AgentDefinition;
import com.switchboardagent.common.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Slf4j
@Service
public class OrderSupportAgent {

    private static final int MAX_TOKENS = 1024;
    static final int MAX_ITERATIONS = 5;

    private final AnthropicClient anthropicClient;
    private final OrderService orderService;
    private final JsonMapper jsonMapper;
    private final String model;

    public OrderSupportAgent(AnthropicClient anthropicClient,
                             OrderService orderService,
                             JsonMapper jsonMapper,
                             @Value("${anthropic.model}") String model) {
        this.anthropicClient = anthropicClient;
        this.orderService = orderService;
        this.jsonMapper = jsonMapper;
        this.model = model;
    }

    public String chat(String userMessage) {
        ArrayNode messages = jsonMapper.createArrayNode();
        messages.addObject()
                .put("role", "user")
                .put("content", userMessage);

        for (int iteration = 1; iteration <= MAX_ITERATIONS; iteration++) {
            String responseJson = anthropicClient.createMessage(buildRequest(messages));
            JsonNode response = jsonMapper.readTree(responseJson);
            JsonNode content = response.path("content");

            messages.addObject()
                    .put("role", "assistant")
                    .set("content", content);

            String stopReason = response.path("stop_reason").asString();
            if (!"tool_use".equals(stopReason)) {
                if ("end_turn".equals(stopReason)) {
                    log.info("Agent finished after {} iteration(s)", iteration);
                } else {
                    log.warn("Agent stopped after {} iteration(s) with unexpected stop_reason={}", iteration, stopReason);
                }
                return extractText(content);
            }

            ArrayNode toolResults = jsonMapper.createArrayNode();
            for (JsonNode block : content) {
                if ("tool_use".equals(block.path("type").asString())) {
                    toolResults.add(runTool(block));
                }
            }
            messages.addObject()
                    .put("role", "user")
                    .set("content", toolResults);
        }

        throw new AgentLoopLimitException(MAX_ITERATIONS);
    }

    ObjectNode runTool(JsonNode toolUse) {
        String toolUseId = toolUse.path("id").asString();
        String name = toolUse.path("name").asString();
        JsonNode input = toolUse.path("input");
        log.info("Running tool {} with input {}", name, input);

        if (!AgentDefinition.ORDER_STATUS_TOOL_NAME.equals(name)) {
            return toolResult(toolUseId, "Unknown tool: " + name, true);
        }

        JsonNode orderId = input.path(AgentDefinition.ORDER_ID_PARAM);
        if (!orderId.isString() || orderId.asString().isBlank()) {
            return toolResult(toolUseId, "Missing or invalid '" + AgentDefinition.ORDER_ID_PARAM + "': expected a non-empty string", true);
        }

        return toolResult(toolUseId, orderService.getOrderStatus(orderId.asString()), false);
    }

    private ObjectNode toolResult(String toolUseId, String content, boolean isError) {
        ObjectNode result = jsonMapper.createObjectNode()
                .put("type", "tool_result")
                .put("tool_use_id", toolUseId)
                .put("content", content);
        if (isError) {
            result.put("is_error", true);
        }
        return result;
    }

    private String buildRequest(ArrayNode messages) {
        ObjectNode request = jsonMapper.createObjectNode();
        request.put("model", model);
        request.put("max_tokens", MAX_TOKENS);
        request.put("system", AgentDefinition.SYSTEM_PROMPT);
        request.set("tools", toolDefinitions());
        request.set("messages", messages);
        return jsonMapper.writeValueAsString(request);
    }

    private ArrayNode toolDefinitions() {
        ArrayNode tools = jsonMapper.createArrayNode();
        ObjectNode tool = tools.addObject();
        tool.put("name", AgentDefinition.ORDER_STATUS_TOOL_NAME);
        tool.put("description", AgentDefinition.ORDER_STATUS_TOOL_DESCRIPTION);
        ObjectNode inputSchema = tool.putObject("input_schema");
        inputSchema.put("type", "object");
        inputSchema.putObject("properties")
                .putObject(AgentDefinition.ORDER_ID_PARAM)
                .put("type", "string")
                .put("description", AgentDefinition.ORDER_ID_DESCRIPTION);
        inputSchema.putArray("required").add(AgentDefinition.ORDER_ID_PARAM);
        return tools;
    }

    private String extractText(JsonNode content) {
        StringBuilder text = new StringBuilder();
        for (JsonNode block : content) {
            if ("text".equals(block.path("type").asString())) {
                text.append(block.path("text").asString());
            }
        }
        return text.toString();
    }
}
