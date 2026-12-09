package com.chestersolution.health.mcpserver;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Simple in-memory cache for openFDA responses. Repeat lookups (the same drug asked twice,
 * or the citation check in assistant-api) return instantly without calling openFDA again.
 * The cache lives as long as the MCP server process.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager("drugLabels");
    }
}
