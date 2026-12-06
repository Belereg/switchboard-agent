package com.switchboardagent.manual;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
public class AnthropicClient {

    private static final String BASE_URL = "https://api.anthropic.com";
    private static final String API_VERSION = "2026-10-21";

    private final RestClient restClient;
    private final JsonMapper jsonMapper;

    public AnthropicClient(RestClient.Builder builder,
                           JsonMapper jsonMapper,
                           @Value("${anthropic.api-key}") String apiKey) {
        this.jsonMapper = jsonMapper;
        this.restClient = builder
                .baseUrl(BASE_URL)
                .defaultHeader("x-api-key", apiKey)
                .defaultHeader("anthropic-version", API_VERSION)
                .build();
    }

    public String createMessage(String requestJson) {
        log.info("LLM request:\n{}", prettyPrint(requestJson));

        String responseJson;
        try {
            responseJson = restClient.post()
                    .uri("/v1/messages")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestJson)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException e) {
            log.error("LLM call failed with status {}:\n{}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new LlmCallException("LLM provider returned " + e.getStatusCode().value(), e);
        } catch (ResourceAccessException e) {
            log.error("LLM call failed: {}", e.getMessage());
            throw new LlmCallException("LLM provider unreachable", e);
        }

        log.info("LLM response:\n{}", prettyPrint(responseJson));
        return responseJson;
    }

    private String prettyPrint(String json) {
        return jsonMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsString(jsonMapper.readTree(json));
    }
}
