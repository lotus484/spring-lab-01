package kz.iitu.reactivedemo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.Map;

/** Variant 6: delay 200 ms, same as /api/slow in the catalogue. */
@RestController
class SlowReactiveController {

    private static final Duration DELAY = Duration.ofMillis(200);

    /** Non-blocking: a timer completes the Mono, no thread waits. */
    @GetMapping("/slow")
    Mono<Map<String, Object>> slow() {
        return Mono.delay(DELAY)
                .map(t -> Map.of("ok", true, "thread", Thread.currentThread().getName()));
    }

    /** The mistake: blocks a Netty event-loop thread for 200 ms. */
    @GetMapping("/blocking")
    Mono<Map<String, Object>> blocking() throws InterruptedException {
        Thread.sleep(DELAY.toMillis());
        return Mono.just(Map.of("ok", true, "thread", Thread.currentThread().getName()));
    }

    /** The fix: the sleep stays, but runs on boundedElastic instead of the event loop. */
    @GetMapping("/blocking-fixed")
    Mono<Map<String, Object>> blockingFixed() {
        return Mono.fromCallable(() -> {
                    Thread.sleep(DELAY.toMillis());
                    return Map.<String, Object>of("ok", true, "thread", Thread.currentThread().getName());
                })
                .subscribeOn(Schedulers.boundedElastic());
    }
}
