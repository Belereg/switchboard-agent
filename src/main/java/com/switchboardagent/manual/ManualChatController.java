package com.switchboardagent.manual;

import com.switchboardagent.common.ChatRequest;
import com.switchboardagent.common.ChatResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ManualChatController {

    private final OrderSupportAgent agent;

    public ManualChatController(OrderSupportAgent agent) {
        this.agent = agent;
    }

    @PostMapping("/chat-manual")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        if (request.message() == null || request.message().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'message' must not be empty");
        }
        return new ChatResponse(agent.chat(request.message()));
    }
}
