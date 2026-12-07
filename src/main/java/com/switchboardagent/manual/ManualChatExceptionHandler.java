package com.switchboardagent.manual;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = ManualChatController.class)
public class ManualChatExceptionHandler {

    @ExceptionHandler(LlmCallException.class)
    public ProblemDetail handleLlmCallFailure(LlmCallException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, e.getMessage());
    }

    @ExceptionHandler(AgentLoopLimitException.class)
    public ProblemDetail handleLoopLimit(AgentLoopLimitException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
    }
}
