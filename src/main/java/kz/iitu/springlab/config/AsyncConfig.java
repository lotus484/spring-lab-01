package kz.iitu.springlab.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Executor size and thread prefix (async-) come from spring.task.execution.* */
@Configuration
@EnableAsync
public class AsyncConfig {
}
