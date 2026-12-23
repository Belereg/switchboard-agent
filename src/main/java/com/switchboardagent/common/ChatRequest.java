package com.switchboardagent.common;

public record ChatRequest(String message) {

    public ChatRequest {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("'message' must not be empty");
        }
    }
}
