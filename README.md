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
- **Tries again when a problem may pass.** A busy provider or a broken connection gets up to 3 tries, with growing waits and a small random part.
- **Asks a backup model when the main one fails.** The backup is set for each use case, so a job that needs exact answers can go without one.
- **Stops asking a provider that is down.** After 5 failed calls in a row, a circuit breaker opens for 30 seconds. Then one call checks the provider, while the others use the backup.
- **Records every authenticated call** with tokens, cost, latency and status, including rejected and failed ones.
- **Keeps keys safe.** Applications never see the provider key, and their own keys are stored only as SHA-256 hashes.
- **Limits how fast each application can call.** 10 quick calls, then 1 new call every 6 seconds. The count is kept in Redis, so several copies of the gateway can share it.
- **Limits what each application can spend in a month.** The highest possible cost is held before the call and replaced by the real cost after it.
- **Reuses answers.** The same question within an hour gets the saved answer, with no AI call and no cost.
- **Keeps the active setup in Redis** for 60 seconds, and removes it when an admin switches the prompt version.
- **Does the paperwork after the answer.** Each call becomes one Kafka event. Separate readers save the log and keep hourly totals, so they never slow the caller down.
- **Records changes.** Switching a prompt version writes an audit record in the same transaction, and Postgres refuses to edit or delete it.
- **Has a web console** at `/console/`, built with React. It shows where the calls go right now, including the state of the circuit breaker, the calls of the last 14 days, cost and budget. Prompts and budgets can be changed there.
- **Registers an application without SQL.** An admin enters a name and a budget and gets a key, which is shown once and stored only as a hash. AI jobs, new prompt versions, backups and new keys are added in the console too.
- **Has a security page** with logins, failed tries, locked addresses and the calls that were stopped. The list of changes can be filtered and downloaded.
- **Lets people in by role.** Admins see every application. Auditors see everything and change nothing. Developers and viewers see only the applications they were given, and that is checked on the server at every request.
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
    M -- yes --> O{Circuit breaker lets the call through?}
    O -- yes --> F[Ask the main provider, up to 3 tries]
    O -- no --> P{Backup set for this use case?}
    F -- still failing --> P
    P -- yes --> Q[Ask the backup once]
    P -- no --> E4[502 PROVIDER_ERROR, 503 PROVIDER_DOWN or 504 PROVIDER_TIMEOUT]
    Q -- error --> E4
    F -- answer --> G[Calculate cost, and save the answer if it is from the main provider]
    Q -- answer --> G
    G --> H[Return the answer]
```

The checks up to the budget run before any provider is called, so a stopped call costs nothing. After the key check, every path sends one event.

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
| Calls continue when Redis is down | A helper should not stop the service | No rate limit, budget or circuit breaker during that time |
| Retry 429, server errors and broken connections, but not a wrong key or a timeout | A wrong key never works, and after a timeout the caller has waited long enough | Some calls that might have worked are given up |
| Backup set for each use case | A simpler summary is fine, but a wrong search filter shows the wrong people | Use cases without a backup return an error |
| Backup answers are not saved | Callers get the main model again as soon as it is back | The same question asks the backup again |
| 20 seconds for Claude, 40 for the backup | Both fit into the 70 seconds that the client waits | A very slow answer is cut off |
| Circuit breaker state in Redis, not in memory | One copy learns that a provider is down, and all copies know it | One more read for each call |
| Console login with a session in Redis, not a JWT | Logging out or switching a person off works at once, on every copy | Nobody can log in while Redis is down |
| The session holds only the identity, and rights are read on every request | Taking away access works at the next click | One small query for each click |
| Login tries are counted before the password is checked, for each email and address | Many tries at the same moment cannot slip through, and a stranger cannot lock out the real user | An office that shares one address shares the count for that address |
| An application that is not yours answers 404, not 403 | Nobody can find out which applications exist | The message is less precise |
| A budget change sends the old value too | When two admins change it together, the second one is told, and nothing is overwritten | They have to look again |
| React and the API have the same address | No CORS, and no token in JavaScript | The console is released together with the gateway |
| `SET NX` picks the one call that tests the provider | Other callers do not wait for a provider that may still be down | That one caller can wait longer |
| Log and totals through Kafka | The caller gets the answer first, and a new report is only a new reader | The usage page can be a moment behind |
| One id per call, used in the event and as the primary key | Kafka can deliver an event twice, and there is still one row | One extra read per saved row |
| Counted ids and totals change in one transaction | A repeated event is not added twice | The list of ids needs cleaning up later |
| Temporary problems are retried, permanent ones go to a failed topic | One bad event cannot block the others | Somebody has to look at the failed topic |
| Audit records in the database transaction, not in Kafka | A change can never be saved without its record | The admin call does one more write |
| `BigDecimal` for cost, and null when the price is unknown | No rounding surprises, and unknown is not reported as free | Reports must handle empty values |
| Plain HTTP calls instead of an AI framework | Every field sent and received is visible | More code to maintain |

## Tech

Java 21, Spring Boot 4, Spring Security, Spring Data JPA, PostgreSQL, Redis, Kafka, Flyway, JUnit, Mockito, Docker, GitHub Actions. The console uses React, MUI, React Query and Vite. Hosted on Render, with the database on Neon.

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

### The console

Add your first admin to `.env` and restart. The admin is made only when nobody can log in yet, and the password needs at least 12 characters.

```
NEXUS_FIRST_ADMIN_EMAIL=you@example.com
NEXUS_FIRST_ADMIN_PASSWORD=choose_a_long_password
```

Node 22.12 or newer is needed for the page.

```bash
cd console
npm install
npm run dev
```

Open http://localhost:5174. The Docker image builds the page itself and serves it at `/console/`.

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

### Trying failures without cost

`dev/pretend-claude.py` is a small local server that acts like Claude and fails on request.

```bash
python3 dev/pretend-claude.py
./mvnw spring-boot:run -Dspring-boot.run.arguments="--nexus.anthropic.base-url=http://localhost:9999 --nexus.anthropic.api-key=not-a-real-key"
curl localhost:9999/mode/busy
```

The modes are `ok`, `busy`, `busy-twice`, `wrong-key` and `silent`. To use Ollama as the backup for a use case, set `backup_provider` and `backup_model` in its `use_case_config` row.

## Code map

| Package | Responsibility |
| --- | --- |
| `controller` | Receives HTTP requests |
| `service` | Runs each call: key, rate limit, setup, prompt, saved answers, budget, retries, backup, circuit breaker, cost and usage |
| `repository` | Reads and writes the database |
| `entity` | Database tables as Java classes |
| `dto` | Data sent back to the caller |
| `exception` | Errors and how they become JSON responses |
| `reader` | Kafka readers: the execution log and the hourly totals |
| `config` | Kafka topics, and what happens when an event fails |
| `console/` | The React console |
| `provider` | The provider interface, with adapters for Claude and Ollama |

## First client

My [employee salary management app](https://github.com/anahebba/Employee-salary-management) uses AI Nexus to explain pay statistics by country. It sends totals only, never names or individual records.

## Known limits

- The rate limit is the same for every application. The monthly budget is set for each one, by changing its row in the database.
- When a provider call times out, the held money is given back, although the provider may still charge for it.
- Calls that ask the same question at the same moment can each reach the provider.
- The online version runs without Kafka. It saves the log directly, and has no hourly totals.
- If Kafka and Postgres are both down, a log row is lost.
- The audit log knows the person for changes made in the console, but not for changes made with the admin key. Changes made directly in the database are not recorded.
- The backup has no circuit breaker of its own, and one that costs more than the main model would need its own budget check.
- If the connection breaks after the provider has done the work, a retry can be paid for twice.
- The `retry-after` header is not read.
- The online version has no backup, because Ollama runs only on my laptop.
- Higher prices for prompts over 100,000 tokens are not handled.
- Logs show that a call succeeded, not that the answer is correct. That needs evals.

## Next

Guardrails, and signing in to the console with Google.
