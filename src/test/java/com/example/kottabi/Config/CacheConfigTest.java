package com.example.kottabi.Config;

import com.example.kottabi.config.CacheConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.support.AbstractValueAdaptingCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/** A cache that always fails (like Redis being down) must not fail the cached methods. */
@SpringJUnitConfig(CacheConfigTest.TestConfig.class)
class CacheConfigTest {

	@Autowired
	private Service service;

	@Test
	void readsFallBackToTheMethodWhenTheCacheFails() {
		assertEquals("value-1", service.read(1));
		assertEquals("value-1", service.read(1));
		assertEquals(2, service.calls(), "every read hits the method while the cache is down");
	}

	@Test
	void evictionsDoNotFailWhenTheCacheFails() {
		service.write(1); // would throw without the error handler
	}

	@Configuration
	@EnableCaching
	@Import(CacheConfig.class)
	static class TestConfig {

		@Bean
		CacheManager cacheManager() {
			SimpleCacheManager manager = new SimpleCacheManager();
			manager.setCaches(List.of(new BrokenCache("items")));
			return manager;
		}

		@Bean
		Service service() {
			return new Service();
		}
	}

	static class Service {

		private final AtomicInteger calls = new AtomicInteger();

		// A method, not the field: the caching proxy does not carry the bean's fields.
		public int calls() {
			return calls.get();
		}

		@Cacheable(value = "items", key = "#id")
		public String read(long id) {
			calls.incrementAndGet();
			return "value-" + id;
		}

		@CacheEvict(value = "items", allEntries = true)
		public void write(long id) {}
	}

	/** Throws on every operation, as RedisCache does when Redis is unreachable. */
	static class BrokenCache extends AbstractValueAdaptingCache {

		private final String name;

		BrokenCache(String name) {
			super(true);
			this.name = name;
		}

		private static RedisConnectionFailureException down() {
			return new RedisConnectionFailureException("Unable to connect to Redis");
		}

		@Override public String getName() { return name; }
		@Override public Object getNativeCache() { return this; }
		@Override protected Object lookup(Object key) { throw down(); }
		@Override public <T> T get(Object key, Callable<T> valueLoader) { throw down(); }
		@Override public void put(Object key, Object value) { throw down(); }
		@Override public void evict(Object key) { throw down(); }
		@Override public void clear() { throw down(); }
	}
}
