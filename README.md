# Quiz Leaderboard — Bajaj Finserv Health Assignment

**Student:** Rajeev Tiwari
**Reg No:** RA2311026010180

---

## Overview

Spring Boot application that polls a quiz API 10 times, deduplicates events across polls using a composite key, aggregates per-participant scores, submits the final sorted leaderboard to the grading endpoint, and then stays running to serve a live HTML dashboard and JSON API.

---

## Features

- 10-poll sequence with 5-second delay between polls
- Deduplication via `roundId + participant` composite key using a `Set<String>`
- Manual exponential backoff retry — up to 3 retries per poll (2s → 4s → 8s), implemented with a plain `for` loop and `Thread.sleep` (no external library)
- Stats tracking: raw events, duplicates dropped, unique events, polls succeeded/failed
- REST endpoints: `GET /results` (full JSON) and `GET /health`
- Live HTML leaderboard dashboard at `localhost:8080` — dark theme, gold/silver/bronze rank highlights, stats cards, submission status banner; auto-refreshes during processing

---

## Tech Stack

| Layer        | Technology                         |
|--------------|------------------------------------|
| Language     | Java 17                            |
| Framework    | Spring Boot 3.5                    |
| Build        | Gradle (Groovy DSL)                |
| HTTP Client  | Spring `RestTemplate`              |
| JSON         | Jackson (bundled with Spring Boot) |
| Boilerplate  | Lombok                             |

---

## Project Structure

```
src/main/java/com/quizleaderboard/
├── QuizLeaderboardApplication.java   # Entry point, CommandLineRunner
├── config/
│   └── AppConfig.java                # RestTemplate @Bean
├── model/
│   ├── QuizEvent.java                # { roundId, participant, score }
│   ├── QuizResponse.java             # { regNo, setId, pollIndex, events }
│   ├── LeaderboardEntry.java         # { participant, totalScore }
│   ├── SubmitRequest.java            # { regNo, leaderboard }
│   ├── SubmitResponse.java           # { regNo, totalPollsMade, submittedTotal, attemptCount }
│   ├── ProcessingStats.java          # { totalRawEvents, totalDuplicatesDropped, totalUniqueEvents, pollsSucceeded, pollsFailed }
│   └── ResultsResponse.java          # { leaderboard, submissionResponse, stats }
├── service/
│   └── QuizService.java              # Full pipeline: poll → dedup → aggregate → submit
├── store/
│   └── ResultsStore.java             # Shared @Component between service and controller
└── controller/
    └── ResultsController.java        # GET /, GET /results, GET /health
```

---

## How to Run

**Prerequisite:** Java 17 or higher installed.

```bash
git clone <repo-url>
cd quiz-leaderboard
./gradlew bootRun
```

The app runs the full pipeline automatically on startup:
1. Polls `GET /quiz/messages?regNo=RA2311026010180&poll={0..9}` ten times
2. Deduplicates and aggregates all events
3. Submits the leaderboard once to `POST /quiz/submit`
4. Keeps the server running — open `http://localhost:8080`

Total runtime before dashboard is ready: ~55 seconds (10 polls × 5s).

---

## How It Works

### Polling
On startup, `QuizService.runFullPipeline()` loops poll index 0 through 9, calling the API via `RestTemplate` and waiting 5 seconds between each call using `Thread.sleep(5000)`.

### Retry with Exponential Backoff
Each poll call is wrapped in a `for` loop with up to `MAX_RETRIES = 3` attempts. On failure the app waits `2^attempt` seconds before the next attempt (2s, 4s, 8s). If all retries fail the poll is skipped gracefully and `pollsFailed` is incremented.

### Deduplication
A `Set<String> seenKeys` holds composite keys in the form `roundId|participant`. Events whose key is already in the set are counted as duplicates and skipped; only the first occurrence is added to the score map.

### Aggregation & Sorting
Unique events accumulate into a `Map<String, Integer>` using `Map.merge(participant, score, Integer::sum)`. After all polls the map is sorted by value descending to produce the leaderboard.

### Submission
`POST /quiz/submit` is called once with `{ regNo, leaderboard }`. The response is stored in `ResultsStore` and displayed at `/results` and on the dashboard.

### Shared State
`ResultsStore` is a Spring `@Component` singleton. `QuizService` writes to it after processing; `ResultsController` reads from it when serving requests. The `processingComplete` flag is `volatile` to ensure visibility across threads.

---

## API Endpoints

| Endpoint   | Method | Response                                                     |
|------------|--------|--------------------------------------------------------------|
| `/`        | GET    | HTML dashboard (loading spinner until processing completes)  |
| `/results` | GET    | JSON: `{ leaderboard, submissionResponse, stats }`           |
| `/health`  | GET    | JSON: `{ status, regNo, processingComplete }`                |

---

## Sample Console Output

```
==========================================
  QUIZ LEADERBOARD — RA2311026010180
==========================================
Starting 10-poll sequence...

[Poll 1/10] Fetching poll index 0...
[Poll 1/10] Received 2 events. (2 new, 0 duplicates)
Waiting 5 seconds...

[Poll 2/10] Fetching poll index 1...
[Poll 2/10] Received 1 events. (1 new, 0 duplicates)
Waiting 5 seconds...

...

========== PROCESSING STATS ==========
Polls succeeded     : 10
Polls failed        : 0
Total raw events    : 15
Duplicate events    : 6
Unique events used  : 9
======================================

---------- LEADERBOARD ---------------
#1  Bob             →  295 pts
#2  Alice           →  280 pts
#3  Charlie         →  260 pts
--------------------------------------

Submitting leaderboard...
Submit Response: { submittedTotal: 835, totalPollsMade: 30, attemptCount: 3 }

==========================================
  SUCCESS! Open http://localhost:8080
  to view the live leaderboard dashboard
==========================================
```

---

## Results

### Startup

![Startup](screenshots/screenshot-startup.png)

### Terminal Output

![Terminal Output — Polls 1–7](screenshots/screenshot-terminal-1.png)

![Terminal Output — Results & Submission](screenshots/screenshot-terminal.png)

```
==========================================
  QUIZ LEADERBOARD — RA2311026010180
==========================================
Starting 10-poll sequence...

[Poll 1/10] Fetching poll index 0...
[Poll 1/10] Received 2 events. (2 new, 0 duplicates)
Waiting 5 seconds...

[Poll 2/10] Fetching poll index 1...
[Poll 2/10] Received 1 events. (1 new, 0 duplicates)
Waiting 5 seconds...

[Poll 3/10] Fetching poll index 2...
[Poll 3/10] Received 2 events. (1 new, 1 duplicates)
Waiting 5 seconds...

[Poll 4/10] Fetching poll index 3...
[Poll 4/10] Received 1 events. (0 new, 1 duplicates)
Waiting 5 seconds...

[Poll 5/10] Fetching poll index 4...
[Poll 5/10] Received 2 events. (1 new, 1 duplicates)
Waiting 5 seconds...

[Poll 6/10] Fetching poll index 5...
[Poll 6/10] Received 1 events. (1 new, 0 duplicates)
Waiting 5 seconds...

[Poll 7/10] Fetching poll index 6...
[Poll 7/10] Received 2 events. (2 new, 0 duplicates)
Waiting 5 seconds...

[Poll 8/10] Fetching poll index 7...
[Poll 8/10] Received 1 events. (0 new, 1 duplicates)
Waiting 5 seconds...

[Poll 9/10] Fetching poll index 8...
[Poll 9/10] Received 2 events. (1 new, 1 duplicates)
Waiting 5 seconds...

[Poll 10/10] Fetching poll index 9...
[Poll 10/10] Received 1 events. (0 new, 1 duplicates)

========== PROCESSING STATS ==========
Polls succeeded     : 10
Polls failed        : 0
Total raw events    : 15
Duplicate events    : 6
Unique events used  : 9
======================================

---------- LEADERBOARD ---------------
#1  Bob             →  295 pts
#2  Alice           →  280 pts
#3  Charlie         →  260 pts
--------------------------------------

Submitting leaderboard...
Request body: {"regNo":"RA2311026010180","leaderboard":[{"participant":"Bob","totalScore":295},{"participant":"Alice","totalScore":280},{"participant":"Charlie","totalScore":260}]}
Raw response: {"regNo":"RA2311026010180","totalPollsMade":41,"submittedTotal":835,"attemptCount":5}
Submit Response: { submittedTotal: 835, totalPollsMade: 41, attemptCount: 5 }

==========================================
  SUCCESS! Open http://localhost:8080
  to view the live leaderboard dashboard
==========================================
```

### Live Dashboard

![Dashboard](screenshots/screenshot-dashboard.png)
