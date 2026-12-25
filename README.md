# AI Nexus

[![Tests](https://github.com/anahebba/ai-nexus-gateway/actions/workflows/test.yml/badge.svg)](https://github.com/anahebba/ai-nexus-gateway/actions/workflows/test.yml)

**A gateway between applications and AI providers.** An application asks for a business task by name. AI Nexus picks the prompt and model, calls the provider, and records tokens, cost and latency.

**Live health check:** https://ai-nexus-cfak.onrender.com/actuator/health (free hosting, so the first request can take about a minute)

## The problem

When every application calls an AI provider directly, prompts and model names end up in application code, provider keys are spread around, and nobody can see the total cost. Changing one prompt means a new release.

With AI Nexus, the application sends only this:

```http
POST /v1/use-cases/insights.country_pay/execute
X-API-Key: <application key>

{ "inputs": { "country": "India", "currency": "INR", "employees": "2,500",
              "average": "1,200,000", "median": "1,100,000",
              "minimum": "400,000", "maximum": "6,000,000" } }
```

There is no model, prompt or provider in the request. The response says what was used and what it cost:

```json
{
  "output": "Across 2,500 active employees, the average annual salary is INR 1,200,000 ...",
  "provider": "ANTHROPIC",
  "model": "claude-haiku-5-5",
  "promptVersion": 1,
  "truncated": false,
  "inputTokens": 130,
  "outputTokens": 194,
  "costUsd": 0.000110,
  "latencyMs": 4394
}
```

## What it does

- **Changes prompts and models without a restart.** The active setup is a row in Postgres. Switching it, or undoing the switch, affects the next call.
- **Works with more than one provider.** Claude and a local Ollama model sit behind one interface.
- **Records every authenticated call** with tokens, cost, latency and status, including rejected and failed ones.
- **Keeps keys safe.** Applications never see the provider key, and their own keys are stored only as SHA-256 hashes.
- **Limits how fast each application can call.** 10 quick calls, then 1 new call every 6 seconds. The count is kept in Redis, so several copies of the gateway can share it.
- **Limits what each application can spend in a month.** The highest possible cost is held before the call and replaced by the real cost after it.
- **Reuses answers.** The same question within an hour gets the saved answer, with no AI call and no cost.
- **Keeps the active setup in Redis** for 60 seconds, and removes it when an admin switches the prompt version.
- **Does the paperwork after the answer.** Each call becomes one Kafka event. Separate readers save the log and keep hourly totals, so they never slow the caller down.
- **Records changes.** Switching a prompt version writes an audit record in the same transaction, and Postgres refuses to edit or delete it.
- **Shows usage** on a small page at `/usage.html`: calls, cost, failures and speed for one application.
- **Gives clear errors** without leaking the provider's internal details.

## How a call works

```mermaid
flowchart TD
    A[Application] --> B{API key valid?}
    B -- no --> E1[401 INVALID_API_KEY]
    B -- yes --> R{Calls left?}
    R -- no --> E6[429 TOO_MANY_REQUESTS]
    R -- yes --> C{Active setup for this use case?}
    C -- no --> E2[404 USE_CASE_NOT_FOUND]
    C -- yes --> D{All prompt inputs present?}
    D -- no --> E3[400 MISSING_INPUT]
    D -- yes --> S{Same question answered in the last hour?}
    S -- yes --> H
    S -- no --> M{Enough budget left?}
    M -- no --> E7[402 BUDGET_USED_UP]
    M -- yes --> F[Call the provider through its adapter]
    F -- error --> E4[502 PROVIDER_ERROR]
    F -- timeout --> E5[504 PROVIDER_TIMEOUT]
    F -- answer --> G[Calculate cost and save the answer]
    G --> H[Return the answer]
```

All these checks run before the provider is called, so a stopped call costs nothing. After the key check, every path sends one event.

```mermaid
flowchart LR
    N[AI Nexus] -- one event per call --> K[(Kafka: ai-call-events)]
    K --> R1[Reader 1] --> L[(execution_log)]
    K --> R2[Reader 2] --> T[(hourly_usage_total)]
    R1 -- event can never be saved --> F[(Kafka: ai-call-events-failed)]
    R2 -- event can never be counted --> F
    N -. Kafka is down .-> L
```

An event carries tokens, cost and status, but never the prompt, the answer or a key.

## Design decisions

| Decision | Why | Trade-off |
| --- | --- | --- |
| Applications call use cases, not models | Prompts and models change in one place | A use case must be set up first |
| Adapter per provider | A new provider is one new adapter; the core code does not change | Provider-specific features need extra thought |
| Prompt, model and limits in one configuration row | Undoing a change restores all of them together | One more table |
| Partial unique index on the active row | The database allows only one active setup per use case | The old row must be switched off first |
| No transaction around the AI call | A slow provider cannot hold database connections | Reading and logging are separate steps |
| Rate limit in a Lua script inside Redis | Two calls cannot use the same last call | A second language in the project |
| Hold the highest possible cost before each call | Calls that arrive together cannot overspend | A call can be stopped when the budget is almost used up |
| Saved answers are found by a hash of the full question | A changed number or prompt gives a new hash, so an old answer is never used | Similar questions in other words are not matched |
| Calls continue when Redis is down | A helper should not stop the service | No rate limit or budget during that time |
| Log and totals through Kafka | The caller gets the answer first, and a new report is only a new reader | The usage page can be a moment behind |
| One id per call, used in the event and as the primary key | Kafka can deliver an event twice, and there is still one row | One extra read per saved row |
| Counted ids and totals change in one transaction | A repeated event is not added twice | The list of ids needs cleaning up later |
| Temporary problems are retried, permanent ones go to a failed topic | One bad event cannot block the others | Somebody has to look at the failed topic |
| Audit records in the database transaction, not in Kafka | A change can never be saved without its record | The admin call does one more write |
| `BigDecimal` for cost, and null when the price is unknown | No rounding surprises, and unknown is not reported as free | Reports must handle empty values |
| Plain HTTP calls instead of an AI framework | Every field sent and received is visible | More code to maintain |

## Tech

Java 21, Spring Boot 4, Spring Data JPA, PostgreSQL, Redis, Kafka, Flyway, JUnit, Mockito, Docker, GitHub Actions. Hosted on Render, with the database on Neon.

## Run it locally

You need Java 21, PostgreSQL, Redis and Kafka. Ollama is optional. Without Kafka, set `nexus.events.enabled=false`, and the log is saved directly.

```bash
createuser ainexus --pwprompt
createdb -O ainexus nexus_v2
```

Create a `.env` file next to `pom.xml`. Git ignores it.

```
DB_PASSWORD=your_database_password
ANTHROPIC_API_KEY=your_claude_api_key
NEXUS_ADMIN_KEY=choose_an_admin_key
```

Start the app. Flyway creates the tables.

```bash
./mvnw spring-boot:run
```

In a second terminal, load the sample data once and make a call. This uses your Claude account and costs a fraction of a cent.

```bash
psql -h localhost -U ainexus -d nexus_v2 -v ON_ERROR_STOP=1 -f dev/seed.sql

curl -X POST localhost:8090/v1/use-cases/insights.narrative/execute \
  -H "X-API-Key: nx_demo_key" -H "Content-Type: application/json" \
  -d '{"inputs":{"headcount":"120","avgSalary":"14.2 lakh","change":"+6%"}}'
```

`nx_demo_key` exists only in this local sample data.

## Tests

```bash
./mvnw test
```

A fake provider replaces the real one, so the tests make no AI calls. Some tests start the full application and need the local database. GitHub Actions runs everything on each push.

### Two copies, one limit

I ran two copies of the gateway on my laptop with one Redis, and sent 100 calls, up to 20 at a time, half to each copy.

| | Let in | Stopped with 429 |
| --- | --- | --- |
| Copy 1 | 5 | 45 |
| Copy 2 | 5 | 45 |
| **Total** | **10** | **90** |

The limit is 10 quick calls, and it held across both copies.

### Readers stopped, nothing lost

I started the gateway without its Kafka readers, made 10 calls, and then started the readers again.

| | Rows in `execution_log` |
| --- | --- |
| Before | 156 |
| After 10 calls, readers stopped | 156 |
| Readers running again | 166 |

All 10 calls were answered, and each one was saved exactly once.

## Code map

| Package | Responsibility |
| --- | --- |
| `controller` | Receives HTTP requests |
| `service` | Runs each call: key, rate limit, setup, prompt, saved answers, budget, cost and usage |
| `repository` | Reads and writes the database |
| `entity` | Database tables as Java classes |
| `dto` | Data sent back to the caller |
| `exception` | Errors and how they become JSON responses |
| `reader` | Kafka readers: the execution log and the hourly totals |
| `config` | Kafka topics, and what happens when an event fails |
| `provider` | The provider interface, with adapters for Claude and Ollama |

## First client

My [employee salary management app](https://github.com/anahebba/Employee-salary-management) uses AI Nexus to explain pay statistics by country. It sends totals only, never names or individual records.

## Known limits

- The rate limit is the same for every application. The monthly budget is set for each one, by changing its row in the database.
- When a provider call times out, the held money is given back, although the provider may still charge for it.
- Calls that ask the same question at the same moment can each reach the provider.
- The online version runs without Kafka. It saves the log directly, and has no hourly totals.
- If Kafka and Postgres are both down, a log row is lost.
- The audit log records what changed and when, but not who, because there is one admin key. Changes made directly in the database are not recorded.
- No automatic retry or fallback to another provider yet.
- Higher prices for prompts over 100,000 tokens are not handled.
- Logs show that a call succeeded, not that the answer is correct. That needs evals.

## Next

Circuit breakers with fallback to another provider, a React admin console, and guardrails.
