# switchboard-agent

An order-support agent with tool calling, written in Java and Spring Boot.

The same agent is built twice in one app:

1. **By hand** (`manual` package, `POST /chat-manual`): raw calls to the Anthropic Messages API with `RestClient`, JSON built and parsed with Jackson, and the agent loop written explicitly.
2. **With Spring AI** (`springai` package, `POST /chat`): coming next.

The goal is to see exactly what an agent framework does for you, and what it hides.

## How the manual agent works

1. The user message, a system prompt and the `get_order_status` tool definition are sent to the LLM.
2. If the response has `stop_reason: tool_use`, the app runs the requested tool and sends the result back as a `tool_result` block.
3. This repeats until the LLM returns a final answer, or until a maximum of 5 iterations is reached.

Every request and response JSON is logged, so each step of the loop is visible in the console.

Error handling:
- Unknown tool or invalid tool arguments: returned to the LLM as a `tool_result` with `is_error: true`.
- Anthropic HTTP or connection errors: `502 Bad Gateway`.
- Iteration limit reached: `500` with a problem detail.
- Empty message: `400 Bad Request`.

## Running it

Requirements: Java 25 and an Anthropic API key.

```bash
export ANTHROPIC_API_KEY=your-key
./mvnw spring-boot:run
```

```bash
curl -X POST http://localhost:8080/chat-manual \
  -H "Content-Type: application/json" \
  -d '{"message": "Where is order 1042?"}'
```

```json
{"answer": "Order 1042 has shipped and is arriving on December 3."}
```

Sample orders: `1042` (shipped), `1043` (processing), `1044` (delivered).

## Tests

```bash
./mvnw test
```

The tests cover tool dispatch by name, the tool_use to end_turn round trip, and the iteration limit.
