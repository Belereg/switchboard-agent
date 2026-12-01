package com.switchboardagent.manual;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Service
public class OrderSupportAgent {

    private static final String SYSTEM_PROMPT = """
            You are an order-support agent for an online shop.
            You help customers with questions about their orders.
            Answer briefly and politely.
            """;
    private static final int MAX_TOKENS = 1024;

    private final AnthropicClient anthropicClient;
    private final JsonMapper jsonMapper;
    private final String model;

    public OrderSupportAgent(AnthropicClient anthropicClient,
                             JsonMapper jsonMapper,
                             @Value("${anthropic.model}") String model) {
        this.anthropicClient = anthropicClient;
        this.jsonMapper = jsonMapper;
        this.model = model;
    }

    public String chat(String userMessage) {
        String requestJson = buildRequest(userMessage);
        String responseJson = anthropicClient.createMessage(requestJson);
        return extractText(responseJson);
    }

    private String buildRequest(String userMessage) {
        ObjectNode request = jsonMapper.createObjectNode();
        request.put("model", model);
        request.put("max_tokens", MAX_TOKENS);
        request.put("system", SYSTEM_PROMPT);

        ObjectNode tool = request.putArray("tools").addObject();
        tool.put("name", OrderStatusTool.NAME);
        tool.put("description", "Get the current status of a customer's order by its order ID.");
        ObjectNode inputSchema = tool.putObject("input_schema");
        inputSchema.put("type", "object");
        inputSchema.putObject("properties")
                .putObject("order_id")
                .put("type", "string")
                .put("description", "The order ID, e.g. 1042");
        inputSchema.putArray("required").add("order_id");

        ArrayNode messages = request.putArray("messages");
        messages.addObject()
                .put("role", "user")
                .put("content", userMessage);

        return jsonMapper.writeValueAsString(request);
    }

    private String extractText(String responseJson) {
        JsonNode response = jsonMapper.readTree(responseJson);
        StringBuilder text = new StringBuilder();
        for (JsonNode block : response.path("content")) {
            if ("text".equals(block.path("type").asString())) {
                text.append(block.path("text").asString());
            }
        }
        return text.toString();
    }
}
