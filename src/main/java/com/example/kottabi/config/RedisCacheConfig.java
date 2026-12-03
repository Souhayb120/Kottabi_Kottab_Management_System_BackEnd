package com.example.kottabi.config;

import java.time.Duration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.BatchStrategies;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;

/**
 * Tunes the Redis cache manager that Spring Boot builds from spring.cache.redis.* (TTL = CACHE_TTL):
 * <ul>
 *   <li>Keys are prefixed with the build time ("kottabi:&lt;build&gt;:eleves::page:0-10-ASC"). Values are
 *       Java-serialized DTOs, so entries written by an older build may not deserialize; each build starts
 *       with fresh keys and the old ones expire with their TTL.</li>
 *   <li>{@code @CacheEvict(allEntries = true)} finds keys with SCAN instead of KEYS, which blocks Redis.</li>
 *   <li>"stats" (dashboard counters) is not evicted by writes; it lives {@link #STATS_TTL} instead.</li>
 * </ul>
 */
@Configuration
public class RedisCacheConfig {

	public static final Duration STATS_TTL = Duration.ofMinutes(1);

	@Bean
	public RedisCacheManagerBuilderCustomizer redisCacheCustomizer(
		RedisConnectionFactory connectionFactory,
		ObjectProvider<BuildProperties> buildProperties
	) {
		String version = keyVersion(buildProperties.getIfAvailable());
		return builder -> {
			RedisCacheConfiguration defaults = builder.cacheDefaults().prefixCacheNameWith("kottabi:" + version + ":");
			builder
				.cacheWriter(RedisCacheWriter.nonLockingRedisCacheWriter(connectionFactory, BatchStrategies.scan(1000)))
				.cacheDefaults(defaults)
				.withCacheConfiguration("stats", defaults.entryTtl(STATS_TTL));
		};
	}

	/** Build time from META-INF/build-info.properties (spring-boot-maven-plugin build-info), or "dev" without it. */
	private static String keyVersion(BuildProperties build) {
		return build == null || build.getTime() == null ? "dev" : Long.toString(build.getTime().getEpochSecond());
	}
}
