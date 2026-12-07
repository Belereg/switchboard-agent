package com.switchboardagent.manual;

public class AgentLoopLimitException extends RuntimeException {

    public AgentLoopLimitException(int maxIterations) {
        super("Agent did not finish within " + maxIterations + " iterations");
    }
}
