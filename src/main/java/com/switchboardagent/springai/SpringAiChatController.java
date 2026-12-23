package com.switchboardagent.springai;

import com.switchboardagent.common.AgentDefinition;
import com.switchboardagent.common.ChatRequest;
import com.switchboardagent.common.ChatResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SpringAiChatController {

    private final ChatClient chatClient;

    public SpringAiChatController(ChatClient.Builder builder, OrderTools orderTools) {
        this.chatClient = builder
                .defaultSystem(AgentDefinition.SYSTEM_PROMPT)
                .defaultTools(orderTools)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String answer = chatClient.prompt()
                .user(request.message())
                .call()
                .content();
        return new ChatResponse(answer);
    }

    @PostMapping("/chat-structured")
    public OrderStatusAnswer chatStructured(@RequestBody ChatRequest request) {
        return chatClient.prompt()
                .user(request.message())
                .call()
                .entity(OrderStatusAnswer.class, ChatClient.EntityParamSpec::useProviderStructuredOutput);
    }
}
