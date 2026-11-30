package com.macro.mall.tiny.config;

import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

/**
 * Redis 配置：
 * 1) RedisTemplate：key 用 String 序列化，value 用 JSON 序列化（手动读写用）；
 * 2) 缓存：通过 RedisCacheManagerBuilderCustomizer 定制（配合 @Cacheable 使用）。
 *
 * 关键点：
 * - Spring Boot 4 中不要用自定义 @Bean RedisCacheManager（会被自动配置覆盖），
 *   要用 RedisCacheManagerBuilderCustomizer 修改自动配置的 builder；
 * - Jackson 3 对应 GenericJacksonJsonRedisSerializer（不是 Jackson2...）；
 * - 缓存必须启用类型信息（enableUnsafeDefaultTyping），否则 @Cacheable 缓存的对象
 *   反序列化后变成 LinkedHashMap，导致 ClassCastException。
 *
 * @author Administrator
 * @date 2026/11/30
 */
@Configuration
public class RedisConfig {

  /** Redis key 的自定义前缀 */
  public static final String REDIS_KEY_DATABASE = "mall";

  /** RedisTemplate：用于手动读写 Redis */
  @Bean
  public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory redisConnectionFactory) {
    RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
    redisTemplate.setConnectionFactory(redisConnectionFactory);
    redisTemplate.setKeySerializer(new StringRedisSerializer());
    redisTemplate.setValueSerializer(jsonSerializer());
    redisTemplate.setHashKeySerializer(new StringRedisSerializer());
    redisTemplate.setHashValueSerializer(jsonSerializer());
    redisTemplate.afterPropertiesSet();
    return redisTemplate;
  }

  /**
   * 定制 Spring Cache 的 RedisCacheManager（Spring Boot 4 正确方式）。
   * - 启用类型信息：JSON 中写入 @class，反序列化时能还原 CommonResult 等具体类型；
   * - 设置 TTL：10 分钟。即使漏删缓存或有人绕过接口改了数据库，脏数据最多存在 10 分钟。
   */
  @Bean
  public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer() {
    return builder -> {
      GenericJacksonJsonRedisSerializer serializer = GenericJacksonJsonRedisSerializer.builder()
          .enableUnsafeDefaultTyping()
          .build();
      RedisCacheConfiguration config = builder.cacheDefaults()
          .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer))
          .entryTtl(Duration.ofMinutes(10));
      builder.cacheDefaults(config);
    };
  }

  /** 手动 RedisTemplate 用的 JSON 序列化器（也带类型信息，保持读写一致） */
  private RedisSerializer<Object> jsonSerializer() {
    return GenericJacksonJsonRedisSerializer.builder()
        .enableUnsafeDefaultTyping()
        .build();
  }
}
