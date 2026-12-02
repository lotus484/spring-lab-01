package kz.iitu.springlab.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/** Caching is enabled here, not on the application class. Store and TTL: application.properties. */
@Configuration
@EnableCaching
public class CacheConfig {
}
