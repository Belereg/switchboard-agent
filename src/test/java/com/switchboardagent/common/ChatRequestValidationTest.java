package com.switchboardagent.common;

import com.switchboardagent.manual.ManualChatController;
import com.switchboardagent.manual.OrderSupportAgent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ManualChatController.class)
class ChatRequestValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderSupportAgent agent;

    @Test
    void emptyMessageIsRejectedWith400() throws Exception {
        mockMvc.perform(post("/chat-manual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(agent);
    }
}
