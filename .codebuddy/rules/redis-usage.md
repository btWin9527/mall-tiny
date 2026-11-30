---
description: mall-tiny 中 Redis 的两种用法（Spring Cache 注解缓存 vs RedisService 手动存储）及 Boot 4 配置陷阱；涉及缓存、验证码、Redis 时参考
alwaysApply: false
enabled: true
---

# Redis 用法

## 先分清两种用途

- **缓存加速**：`PmsBrandController` 用 `@Cacheable(value = "brand", key = "'listAll'")`，key 为 `brand::listAll`；增删改用 `@CacheEvict` 清同一 key
- **数据存储**：`UmsMemberServiceImpl` 用 `RedisService` 手动 `set` / `expire` / `get` 存验证码，key 为 `portal:authCode:<手机号>`，TTL 120 秒（配置在 `application.yaml` 的 `redis.key.*`）

缓存丢了能回源查库，数据存储丢了就没了，不要混用思路。

## 手写 Redis 服务代码

- `RedisService` 按 Redis 数据结构分 String / Hash / Set / List 四组，底层是 `RedisTemplate<String, Object>` 的 `opsForXxx()`
- **新代码一律构造器注入**（`@RequiredArgsConstructor` + `private final`）；`RedisServiceImpl` 的 `@Autowired` 是历史遗留，不要模仿
- TTL 优先一步到位：`set(key, value, time, TimeUnit.SECONDS)`；`set` + `expire` 两步非原子
- `get()` 可能返回 null，先判空再调用方法（现有验证码校验直接 `.toString()` 是已知缺陷）
- Redis key 用冒号分层，如 `业务:功能:标识`，便于前缀筛选和批量删除

## Boot 4 配置陷阱（容易写错）

- 前缀是 `spring.data.redis.*`，`spring.redis.*` 已废弃（IDE 标红线、启动失败）
- 依赖三件套：`spring-boot-starter-data-redis` + `commons-pool2` + `spring-boot-starter-cache`
- Lettuce 默认不开连接池；配了 `lettuce.pool.*` 就必须有 `commons-pool2`
- `RedisConfig` 用 `RedisCacheManagerBuilderCustomizer` 定制，**不要**自己 new `RedisCacheManager`
- 序列化用 `GenericJacksonJsonRedisSerializer` + `enableUnsafeDefaultTyping()`，否则反序列化变 `LinkedHashMap` → `ClassCastException`
- 启动类 `@EnableCaching` 只需一处
