# AGENTS.md

Guidance for AI coding agents and contributors working on this repository.

## Project

An order-support agent with tool calling, implemented twice in one Spring Boot app so the two approaches can be compared:

- `manual`: raw Anthropic Messages API over `RestClient`, JSON built and parsed by hand with Jackson, explicit agent loop.
- `springai`: the same agent with Spring AI 2.1 (`ChatClient`, `@Tool`, `SimpleLoggerAdvisor`, structured output).
- `common`: what both share: system prompt and tool definition (`AgentDefinition`), order data (`OrderService`), request and response records.

`springai` must never depend on `manual`, and `manual` must never use Spring AI. Both must keep working.

## Endpoints

- `POST /chat-manual`: manual agent
- `POST /chat`: Spring AI agent, free-text answer
- `POST /chat-structured`: Spring AI agent, typed `OrderStatusAnswer`

All take `{"message": "..."}`.

## Stack

- Java 25, Maven (use the wrapper)
- Spring Boot 4.2: Jackson 3 (`tools.jackson.*`), RestClient from `spring-boot-starter-restclient`
- Spring AI 2.1 with `spring-ai-starter-model-anthropic`
- Lombok (processor configured in `maven-compiler-plugin`)
- Model: `claude-sonnet-5-5`

## Commands

```bash
ANTHROPIC_API_KEY=dummy ./mvnw clean test   # tests never call the real API
ANTHROPIC_API_KEY=<real key> ./mvnw spring-boot:run
```

## Conventions

- Keep code small and readable. No extra abstraction layers, no generic provider interfaces, no premature configuration.
- No code comments or Javadoc; names should carry the meaning.
- Use the latest non-deprecated APIs and properties. Spring AI 2.x differs from 1.x and many online examples are outdated: check the Spring AI 2.1 reference or the jar metadata before adding code or properties.
- Tool-calling JSON differs between providers; check the provider's current API docs for exact shapes.
- Tests: plain unit tests with mocks where possible. No test may call the real LLM API.
- Small, focused commits with plain imperative messages.

## Secrets

The repository is public. The API key is only read from the `ANTHROPIC_API_KEY` environment variable through `application.properties`. Never commit a key, a `.env` file, or logs containing one.

## Out of scope

RAG and vector stores, MCP, persistent chat memory, streaming, a UI, authentication, deployment, multiple agents.
