package kz.iitu.springlab.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Thread prefix (sched-) comes from spring.task.scheduling.thread-name-prefix. */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
