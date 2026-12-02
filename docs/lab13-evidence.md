# Lab 13 — evidence

**Variant 6** · cache: `CatalogueService.search` in **Redis** · @Async: **loan receipt PDF** ·
@Scheduled: **reservation expiry, fixedDelay 60 s** · load test: **200 ms delay · Tomcat pool 20 · concurrency 150**

Load generator: `oha` (the same for every run). Machine: _fill in (CPU, cores, OS)_.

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
| Through the proxy (`/api/loans`) | | http-nio-8080-exec-… | async-… |
| Self-invocation (`/api/loans/self-invocation`) | ≈ 2.0 | http-nio-8080-exec-… | **the same** http-nio thread |

Self-invocation: `this.renderReceipt()` calls the real object, not the Spring proxy, so the
`@Async` advice never runs and the request thread does the 2-second work itself.

## Task 3 — @Scheduled

`ReservationExpiryJob.expireReservations()` — `fixedDelay = 60 s` (touches the database, so the
next run starts 60 s after the previous one *finishes*). Log line: `N reservations expired (thread sched-1)`.
The seed data has two already-expired reservations, so the first run reports 2, later runs 0.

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
| MVC, platform threads (pool of 20) | 150 | | | | |
| MVC, virtual threads | 150 | | | | |
| WebFlux, Mono.delay | 150 | | | | |
| WebFlux, Thread.sleep on the event loop | 150 | | | | |
| WebFlux, sleep on boundedElastic | 150 | | | | |

Event-loop threads on this machine (= CPU cores): ___ → predicted `/blocking` ceiling = cores / 0.2 s = ___ req/s.
boundedElastic cap = 10 × cores = ___ threads → predicted ceiling = ___ / 0.2 s = ___ req/s.

## Explanation (Little's law)

1. With platform threads the pool of 20 is the bottleneck: 20 threads each held for 200 ms give at most 100 req/s, and the measured ___ req/s is just below that because of request overhead and warm-up.
2. Because 150 clients share 20 workers, most requests wait in Tomcat's queue, which is why p50 is about 1.5 s rather than 200 ms.
3. Virtual threads remove the 20-thread cap, so all 150 requests sleep at once and throughput rises towards 150 / 0.2 = 750 req/s, with p50 close to the 200 ms delay.
4. `Mono.delay` behaves like virtual threads — no thread waits, a timer completes the response — so it also approaches 750 req/s; while `/blocking` holds one of only ___ event-loop threads for 200 ms each, which caps it at ___ req/s.
5. Moving the sleep to `boundedElastic` recovers only part of the throughput, because that is still a pool of 10 × cores threads: its ceiling is ___ / 0.2 s, below the 750 req/s that non-blocking code reaches.

_Surprises:_ fill in anything that did not match (e.g. errors from `ulimit -n`, or the client machine itself being the limit).

## Choice for the catalogue

Virtual threads: one property, the existing blocking JPA/JDBC code keeps working, and the real
limit then becomes the database connection pool (Hikari, 10 by default), not the thread count.
WebFlux would require a reactive driver (R2DBC) and rewriting every repository and the security chain.

> Before merging lab13: remove the `/api/slow` `permitAll()` line from `SecurityConfig`.
