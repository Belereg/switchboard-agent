# switchboard-agent

An order-support agent with tool calling, written in Java and Spring Boot.

The same agent is built twice in one app:

1. **By hand** (`manual` package, `POST /chat-manual`): raw calls to the Anthropic Messages API with `RestClient`, JSON built and parsed with Jackson, and the agent loop written explicitly.
2. **With Spring AI 2.1** (`springai` package, `POST /chat` and `POST /chat-structured`): `ChatClient`, a `@Tool` method and `SimpleLoggerAdvisor`.

Both use the same system prompt, tool definition and order data, from the `common` package.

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
- Empty message: `400 Bad Request` (validated in `ChatRequest`, shared by all endpoints).

## How the Spring AI agent works

- `OrderTools.getOrderStatus` is annotated with `@Tool`. Spring AI generates the tool schema from the method signature, so the parameter name comes from the Java parameter (`orderId`). The manual tool definition uses the same name, so both send an identical schema.
- `ChatClient` is built with the system prompt, the tool and `SimpleLoggerAdvisor`. `POST /chat` is a single call: `prompt().user(message).call().content()`.
- `POST /chat-structured` ends with `.entity(OrderStatusAnswer.class)` instead of `.content()`. The JSON schema of the record is sent to Anthropic as a native structured output, so the final answer is a typed Java object instead of free text.

## Raw API vs. Spring AI

| | Manual (`manual`) | Spring AI (`springai`) |
|---|---|---|
| Lines of code (without blank lines and imports) | 185 | 32 |
| HTTP client, headers, API version | written by hand | auto-configured from `spring.ai.anthropic.*` |
| Tool schema | JSON built by hand | generated from `@Tool` and `@ToolParam` |
| Agent loop | explicit loop that continues while `stop_reason` is `tool_use` | internal to the framework |
| Loop limit | 5 iterations, chosen in code | `spring.ai.tools.limits.*`: 150 tool calls in total and 40 per tool by default |
| Tool errors | `tool_result` with `is_error: true`, written by hand | sent back to the model by default (`spring.ai.tools.throw-exception-on-error=false`) |
| Anthropic HTTP errors | mapped to `502`, no retries | the Anthropic SDK retries 2 times on 408, 409, 429, 5xx and connection errors (`spring.ai.anthropic.max-retries`), then a default `500` |
| Logging | raw request and response JSON | `SimpleLoggerAdvisor`: Spring AI's request and response objects, not the HTTP body |
| Structured output | not implemented | one call: `.entity(Record.class)` |

**What was gained:** about 6x less code, schema generation from plain Java, retries, tool-call limits, and structured output nearly for free. Switching to another provider is mostly a dependency and properties change.

**What was lost:**
- **Visibility:** the loop and the exact JSON on the wire are hidden. When the model does something unexpected, you read framework logs and source code instead of your own.
- **Control:** limits and error behaviour come from framework defaults and properties. The defaults are far more permissive than the manual version (150 tool calls vs. 5 iterations), and the cost of a runaway loop grows with them.

**Takeaway:** Spring AI is the right choice for production code, but only after building the loop once by hand. Without that, the framework defaults are just magic numbers.

## Running it

Requirements: Java 25 and an Anthropic API key.

```bash
export ANTHROPIC_API_KEY=your-key
./mvnw spring-boot:run
```

On Windows (PowerShell):

```powershell
$env:ANTHROPIC_API_KEY="your-key"
.\mvnw.cmd spring-boot:run
```

```bash
curl -X POST http://localhost:8080/chat-manual \
  -H "Content-Type: application/json" \
  -d '{"message": "Where is order 1042?"}'
```

```json
{"answer": "Order 1042 has shipped and is arriving on December 3."}
```

The same request works on `/chat`. `/chat-structured` returns:

```json
{
  "orders": [{"orderId": "1042", "status": "Shipped, arriving on December 3"}],
  "message": "Your order is on its way."
}
```

Sample orders: `1042` (shipped), `1043` (processing), `1044` (delivered).

## Tests

```bash
./mvnw test
```

- Manual agent: tool dispatch by name, the tool_use to end_turn round trip, and the iteration limit.
- Validation: an empty message is rejected with `400` before reaching the agent.
- Spring AI: the `@Tool` method is exposed as `get_order_status` with a generated input schema, and it can be called.
