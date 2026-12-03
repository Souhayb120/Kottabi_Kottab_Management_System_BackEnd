package com.example.kottabi.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Configuration;

/**
 * Redis is a cache, not a dependency: when it is down or times out, a cache read counts as a miss
 * (the method runs against the database) and writes/evictions are skipped, instead of failing the request.
 * Entries that miss an eviction during an outage expire with spring.cache.redis.time-to-live.
 */
@Slf4j
@Configuration
public class CacheConfig implements CachingConfigurer {

	@Override
	public CacheErrorHandler errorHandler() {
		return new LoggingCacheErrorHandler();
	}

	static class LoggingCacheErrorHandler implements CacheErrorHandler {

		// One line per failure, without the stack trace: an outage would otherwise flood the log.
		private static void warn(String operation, Cache cache, Object key, RuntimeException e) {
			log.warn("Cache {} failed on '{}' (key {}), falling back to the database: {}",
				operation, cache.getName(), key, e.getMessage());
		}

		@Override
		public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
			warn("get", cache, key, e);
		}

		@Override
		public void handleCachePutError(RuntimeException e, Cache cache, Object key, Object value) {
			warn("put", cache, key, e);
		}

		@Override
		public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
			warn("evict", cache, key, e);
		}

		@Override
		public void handleCacheClearError(RuntimeException e, Cache cache) {
			warn("clear", cache, "*", e);
		}
	}
}
