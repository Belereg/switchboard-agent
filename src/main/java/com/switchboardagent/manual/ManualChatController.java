package com.switchboardagent.manual;

import com.switchboardagent.common.ChatRequest;
import com.switchboardagent.common.ChatResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ManualChatController {

    private final OrderSupportAgent agent;

    public ManualChatController(OrderSupportAgent agent) {
        this.agent = agent;
    }

    @PostMapping("/chat-manual")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        return new ChatResponse(agent.chat(request.message()));
    }
}
