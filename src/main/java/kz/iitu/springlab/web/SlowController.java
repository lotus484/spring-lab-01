package kz.iitu.springlab.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Task 4: an endpoint that only waits. Variant 6 delay = 200 ms. */
@RestController
public class SlowController {

    @GetMapping("/api/slow")
    Map<String, Object> slow() throws InterruptedException {
        Thread.sleep(200);
        return Map.of("ok", true, "thread", Thread.currentThread().toString());
    }
}
