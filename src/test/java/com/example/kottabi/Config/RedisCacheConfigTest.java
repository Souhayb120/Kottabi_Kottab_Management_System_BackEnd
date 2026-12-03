package com.example.kottabi.Config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.kottabi.config.RedisCacheConfig;
import java.time.Duration;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheManager.RedisCacheManagerBuilder;
import org.springframework.data.redis.connection.RedisConnectionFactory;

class RedisCacheConfigTest {

	private static final Duration CACHE_TTL = Duration.ofMinutes(10);

	/** The builder as Spring Boot hands it over: defaults from spring.cache.redis.*, then our customizer. */
	private static RedisCacheManagerBuilder customize(BuildProperties build) {
		RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);
		@SuppressWarnings("unchecked")
		ObjectProvider<BuildProperties> provider = mock(ObjectProvider.class);
		when(provider.getIfAvailable()).thenReturn(build);

		RedisCacheManagerBuilder builder = RedisCacheManager.builder(connectionFactory)
			.cacheDefaults(RedisCacheConfiguration.defaultCacheConfig().entryTtl(CACHE_TTL));
		new RedisCacheConfig().redisCacheCustomizer(connectionFactory, provider).customize(builder);
		return builder;
	}

	private static Duration ttl(RedisCacheConfiguration config) {
		return config.getTtlFunction().getTimeToLive("key", "value");
	}

	@Test
	void keysArePrefixedWithTheBuildTime() {
		Properties entries = new Properties();
		entries.put("time", "2026-12-03T22:00:00Z");
		RedisCacheManagerBuilder builder = customize(new BuildProperties(entries));

		assertEquals("kottabi:1796335200:eleves::", builder.cacheDefaults().getKeyPrefixFor("eleves"));
	}

	@Test
	void keysUseDevWithoutBuildInfo() {
		assertEquals("kottabi:dev:eleves::", customize(null).cacheDefaults().getKeyPrefixFor("eleves"));
	}

	@Test
	void statsExpireAfterOneMinuteAndOtherCachesKeepCacheTtl() {
		RedisCacheManagerBuilder builder = customize(null);
		RedisCacheConfiguration stats = builder.getCacheConfigurationFor("stats").orElseThrow();

		assertEquals(RedisCacheConfig.STATS_TTL, ttl(stats));
		assertEquals("kottabi:dev:stats::", stats.getKeyPrefixFor("stats"));
		assertEquals(CACHE_TTL, ttl(builder.cacheDefaults()));
	}
}
