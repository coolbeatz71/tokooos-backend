package com.tokooos.shared.infrastructure.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.ObjectMapper;

/**
 * Builds the two cache levels and the channel that keeps them agreeing.
 *
 * <p>
 * The near level is deliberately small and short lived. It exists to absorb
 * repeated reads inside a request or two, not to hold anything for long: the
 * shared level is what makes instances agree, and the signal is what stops
 * the near level outliving a change.
 */
@Configuration(proxyBeanMethods = false)
public class CacheConfiguration {

    /**
     * How many values the near level holds before evicting the coldest.
     */
    private static final int NEAR_ENTRIES = 10_000;

    /**
     * How long a near value survives without being told anything.
     *
     * <p>
     * Short, because this is the window in which a missed signal would show
     * as stale data. The signal is what normally clears it; this is the floor
     * under that if a signal is ever lost.
     */
    private static final Duration NEAR_LIFETIME = Duration.ofSeconds(60);

    /**
     * Supplies the near level.
     *
     * @return the in-process cache, private to this instance
     */
    @Bean
    Cache<String, Object> nearCache() {
        return Caffeine.newBuilder().maximumSize(NEAR_ENTRIES).expireAfterWrite(NEAR_LIFETIME).build();
    }

    /**
     * Supplies the shared level, reading and writing values as JSON.
     *
     * <p>
     * JSON rather than Java serialization, so a value written by one version
     * of the application can be read by the next and nothing in the cache
     * depends on a class file staying identical.
     *
     * @param connections how to reach the shared level
     * @return the template values are read and written through
     */
    @Bean
    RedisTemplate<String, Object> sharedCache(RedisConnectionFactory connections) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();

        template.setConnectionFactory(connections);
        template.setKeySerializer(StringRedisSerializer.UTF_8);
        template.setValueSerializer(GenericJacksonJsonRedisSerializer.builder().build());

        return template;
    }

    /**
     * Supplies the cache every caller sees.
     *
     * @param near the in-process level
     * @param shared the shared level
     * @param signals how an eviction is announced
     * @param json how a shared value is read back into its own type
     * @return the cache behind the port
     */
    @Bean
    TwoLevelCache cacheStore(
            Cache<String, Object> near,
            RedisTemplate<String, Object> shared,
            StringRedisTemplate signals,
            ObjectMapper json) {
        return new TwoLevelCache(near, shared, signals, json);
    }

    /**
     * Listens for evictions announced by any instance, including this one.
     *
     * <p>
     * Hearing one's own announcement costs a repeated invalidation of a key
     * already gone, which is cheaper than the bookkeeping that would avoid it.
     *
     * @param connections how to reach the channel
     * @param cache the cache whose near level is dropped on a signal
     * @return the container holding the subscription open
     */
    @Bean
    RedisMessageListenerContainer evictionSignals(RedisConnectionFactory connections, TwoLevelCache cache) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();

        container.setConnectionFactory(connections);
        container
                .addMessageListener(
                        (message, pattern) -> cache.dropLocally(new String(message.getBody(), StandardCharsets.UTF_8)),
                        ChannelTopic.of(TwoLevelCache.CHANNEL));

        return container;
    }

}
