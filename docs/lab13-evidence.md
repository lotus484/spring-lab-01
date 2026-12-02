# Lab 13 — evidence

**Variant 6** · cache: `CatalogueService.search` in **Redis** · @Async: **loan receipt PDF** ·
@Scheduled: **reservation expiry, fixedDelay 60 s** · load test: **200 ms delay · Tomcat pool 20 · concurrency 150**

Load generator: `oha` (the same for every run). Measured on GitHub Actions (`.github/workflows/lab13.yml`, run #1):
ubuntu-latest, **4 cores** (AMD EPYC 7763), Java 21 (Temurin), Redis 7 as a service container.

## Task 1 — cache (Redis)

```bash
docker run -d -p 6379:6379 redis:7-alpine
./mvnw spring-boot:run

curl -u user:user123 "http://localhost:8080/api/catalogue/search?q=java"   # select in the log
curl -u user:user123 "http://localhost:8080/api/catalogue/search?q=java"   # no select
curl -u admin:admin123 -X PUT -H "Content-Type: application/json" \
     -d '{"title":"Effective Java, 3rd ed."}' http://localhost:8080/api/catalogue/books/2
curl -u user:user123 "http://localhost:8080/api/catalogue/search?q=java"   # select again (evicted)

docker exec -it <redis-container> redis-cli KEYS "catalogue*"
docker exec -it <redis-container> redis-cli TTL "catalogue::java"           # ≤ 600 s
```

Measured (run #1):

| Step | `select` statements logged |
|---|---|
| 1st `search?q=java` | 1 |
| 2nd identical search | **0** (served from Redis) |
| after `PUT /books/2` | 1 (entry evicted, fresh title returned) |

`redis-cli KEYS "catalogue*"` → `catalogue::java`; `redis-cli TTL catalogue::java` → `600` s.

Every write path (`create`, `update`, `delete`) evicts with `allEntries = true`: the key is the
search query, so one changed book can appear in many cached result lists. The cached value is
`List<BookDto>` (a `Serializable` record), never the `Book` entity.

## Task 2 — @Async

```bash
curl -u user:user123 -X POST -w "%{time_total}\n" "http://localhost:8080/api/loans?bookId=1&member=user"
curl -u user:user123 -X POST -w "%{time_total}\n" "http://localhost:8080/api/loans/self-invocation?bookId=1&member=user"
```

| Call | time_total, s | Thread in controller | Thread in `renderReceipt` |
|---|---|---|---|
| Through the proxy (`/api/loans`) | **0.090** | http-nio-8080-exec-10 | **async-1** |
| Self-invocation (`/api/loans/self-invocation`) | **2.086** | http-nio-8080-exec-2 | **http-nio-8080-exec-2** (same thread) |

Self-invocation: `this.renderReceipt()` calls the real object, not the Spring proxy, so the
`@Async` advice never runs and the request thread does the 2-second work itself.

## Task 3 — @Scheduled

`ReservationExpiryJob.expireReservations()` — `fixedDelay = 60 s` (touches the database, so the
next run starts 60 s after the previous one *finishes*). Log line: `N reservations expired (thread sched-1)`.
The seed data has two already-expired reservations. Measured log:

```
20:43:52 [sched-1] ReservationExpiryJob : 2 reservations expired (thread sched-1)
20:44:52 [sched-1] ReservationExpiryJob : 0 reservations expired (thread sched-1)
```

The two runs are 60.004 s apart — fixedDelay 60 s.

## Task 4 — ceiling (Little's law), computed before measuring

L = λ · W  ⇒  λ_max = threads / delay = **20 / 0.200 s = 100 req/s**.
With 150 concurrent clients and only 20 workers, 130 requests queue, so expected
latency ≈ 150 / 100 = **1.5 s** (p50 near 1.5 s, not 200 ms).

Virtual threads: no 20-thread cap, so λ ≈ 150 / 0.2 s = **750 req/s**, latency ≈ 200 ms.

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=perf
oha -n 500  -c 50  http://localhost:8080/api/slow   # warm-up, discard
oha -n 2000 -c 150 http://localhost:8080/api/slow   # measure
# then uncomment spring.threads.virtual.enabled=true in application-perf.properties, restart, repeat

cd reactive-demo && ../mvnw spring-boot:run         # port 8081, Netty (uses the root wrapper)
oha -n 500  -c 50  http://localhost:8081/slow   ;  oha -n 2000 -c 150 http://localhost:8081/slow
oha -n 500  -c 50  http://localhost:8081/blocking ; oha -n 2000 -c 150 http://localhost:8081/blocking
oha -n 500  -c 50  http://localhost:8081/blocking-fixed ; oha -n 2000 -c 150 http://localhost:8081/blocking-fixed
```

## Results

| Configuration | Concurrency | req/s | p50, ms | p99, ms | Errors |
|---|---|---|---|---|---|
| MVC, platform threads (pool of 20) | 150 | 99.2 | 1614 | 2021 | 0 |
| MVC, virtual threads | 150 | 694.0 | 202 | 271 | 0 |
| WebFlux, Mono.delay | 150 | 702.5 | 201 | 268 | 0 |
| WebFlux, Thread.sleep on the event loop | 150 | 19.9 | 2808 | 99 486 | 0 |
| WebFlux, sleep on boundedElastic | 150 | 191.9 | 800 | 1002 | 0 |

All runs: `oha -n 2000 -c 150` after a `-n 500 -c 50` warm-up, 2000/2000 responses 200.
Thread field: platform `http-nio-8080-exec-2`; virtual `VirtualThread[#44,tomcat-handler-1]/runnable@ForkJoinPool-1-worker-2`;
`/slow` `parallel-2`; `/blocking` `reactor-http-epoll-1`; `/blocking-fixed` `boundedElastic-1`. Startup log: `Netty started on port 8081`.

Event-loop threads on this machine (= CPU cores): **4** → predicted `/blocking` ceiling = 4 / 0.2 s = **20 req/s** (measured 19.9).
boundedElastic cap = 10 × cores = **40** threads → predicted ceiling = 40 / 0.2 s = **200 req/s** (measured 191.9).

## Explanation (Little's law)

1. With platform threads the 20-thread pool is the bottleneck: 20 / 0.2 s = 100 req/s, and we measured 99.2 req/s — within 1 % of the ceiling, the gap is request overhead.
2. Because 150 clients share 20 workers, 130 requests always wait in Tomcat's queue, so L = λ·W gives W = 150 / 100 = 1.5 s — the measured p50 is 1.61 s, not 200 ms.
3. Virtual threads remove the 20-thread cap, so all 150 requests sleep at once: 150 / 0.2 = 750 req/s is the ceiling and we measured 694 req/s with p50 202 ms, i.e. almost pure delay.
4. `Mono.delay` needs no thread at all while it waits, so it behaves like virtual threads (702 req/s, p50 201 ms); `/blocking` holds one of only 4 event-loop threads for 200 ms, so 4 / 0.2 = 20 req/s, and we measured 19.9.
5. `boundedElastic` recovers only part of it, because it is still a pool — 10 × 4 cores = 40 threads → 40 / 0.2 = 200 req/s (measured 191.9; p50 800 ms ≈ 150 / 191.9 req/s — the queueing L = λ·W predicts), far below the 750 req/s of code that does not block.

_Surprises:_
- VT and `Mono.delay` reached ~700, not 750 req/s. A finite run of 2000 requests at c = 150 is about 13.3 "waves" of 200 ms plus ramp-up/ramp-down and connection setup, so ~2.85 s instead of 2.67 s — the steady-state rate is close to 750.
- `/blocking` had a p99 of **99.5 s** although p50 was 2.8 s. Each connection is pinned to one event-loop thread, so the load is not shared evenly: about 80 requests landed on a loop that was already deeply backlogged and waited for everything queued before them. A blocked event loop does not just cut throughput, it makes the tail unbounded.
- Tests on CI: 12 of 13 pass. The one error is the existing lab 12 `BookPostgresIntegrationTest` — Testcontainers could not find Docker on the runner; it is unrelated to lab 13.

## Choice for the catalogue

Virtual threads: one property, the existing blocking JPA/JDBC code keeps working, and the real
limit then becomes the database connection pool (Hikari, 10 by default), not the thread count.
WebFlux would require a reactive driver (R2DBC) and rewriting every repository and the security chain.

> Before merging lab13: remove the `/api/slow` `permitAll()` line from `SecurityConfig`.
