# 学习清单

> 围绕本项目真实代码的知识点笔记：少叙述，多看示例。
>
> **已掌握**：Java 基础、Spring Boot 基础操作
> **当前项目涉及**：MyBatis、Spring Cache、RedisService、Spring Security + JWT
> **待补**：见最后一节

---

## 一、MyBatis

### 1.1 文件地图与调用链

核心角色：`SqlSessionFactory`（启动自动创建）→ `SqlSession` → Mapper 接口 → Mapper XML → 实体。

```
src/main/java/com/macro/mall/tiny/
├── mbg/
│   ├── Generator.java             # 跑 main() 生成代码
│   ├── CommentGenerator.java      # 字段注释 + @Schema
│   ├── mapper/PmsBrandMapper.java
│   └── model/{PmsBrand, PmsBrandExample}.java
└── service/impl/PmsBrandServiceImpl.java
src/main/resources/
├── generator.properties、generatorConfig.xml
├── application.yaml
└── com/macro/mall/tiny/mbg/mapper/PmsBrandMapper.xml
```

调用链：

```
Controller.getBrandList()
  → Service.listAllBrand()
    → brandMapper.selectByExample(new PmsBrandExample())
      → PmsBrandMapper.xml 的 selectByExample
        → pms_brand 表
```

`SqlSessionFactory` 不用手写：`pagehelper-spring-boot-starter` 传递依赖了 `mybatis-spring-boot-starter`。

### 1.2 依赖与配置

| 依赖 | 作用 |
|---|---|
| `pagehelper-spring-boot-starter` | MyBatis Starter + 分页插件 |
| `mybatis-generator-core` | 代码生成器（跑 Generator 时用） |
| `druid-spring-boot-4-starter` | 连接池：复用连接，避免频繁创建销毁 |
| `mysql-connector-j` | MySQL 驱动 |

```yaml
mybatis:
  mapper-locations:
    - classpath:dao/*.xml
    - classpath*:com/**/mapper/*.xml   # 扫描 PmsBrandMapper.xml
```

`mapper-locations` 告诉 MyBatis 去哪找 XML；`classpath*` 能扫多个 jar / 目录。

### 1.3 Mapper 接口 ↔ XML

```java
public interface PmsBrandMapper {
    List<PmsBrand> selectByExample(PmsBrandExample example);
}
```
```xml
<mapper namespace="com.macro.mall.tiny.mbg.mapper.PmsBrandMapper">
  <select id="selectByExample" ...>
```

- `namespace` = 接口全限定名，`id` = 方法名；只有接口没实现类也能注入，靠动态代理
- `#{id}` 预编译占位符，`${id}` 字符串拼接（SQL 注入风险）

### 1.4 resultMap

```xml
<resultMap id="BaseResultMap" type="...PmsBrand">
  <id     column="id"           jdbcType="BIGINT"  property="id" />
  <result column="first_letter" jdbcType="VARCHAR" property="firstLetter" />
</resultMap>
<resultMap extends="BaseResultMap" id="ResultMapWithBLOBs" type="...PmsBrand">
  <result column="brand_story" jdbcType="LONGVARCHAR" property="brandStory" />
</resultMap>
```

- `column` = 数据库列，`property` = Java 属性；下划线转驼峰
- BLOB 大字段单独拆出，避免列表查询读到
- `<id>` 主键映射，影响缓存与结果去重

### 1.5 动态 SQL

| 标签 | 作用 | 位置 |
|---|---|---|
| `<if test="...">` | 条件判断 | `:86` distinct、`:151` insertSelective |
| `<where>` | 去掉开头 AND/OR | `:20` Example_Where_Clause |
| `<trim>` | 自定义前后缀 | `:23` 括号、`:150` 拼 INSERT 列 |
| `<set>` | 去掉末尾逗号 | `:223` updateByExampleSelective |
| `<foreach>` | 遍历集合 | `:21` 条件、`:37` IN 查询 |
| `<choose>/<when>/<otherwise>` | 多分支 | `:25-41` |
| `<sql>` + `<include>` | 复用 SQL 片段 | `:19`、`:77` Base_Column_List |

练习：逐行读 `Example_Where_Clause`（`:19-47`），看 `Criterion` 四种状态（`noValue`/`singleValue`/`betweenValue`/`listValue`）如何生成 SQL。

### 1.6 Example 模式

```java
PmsBrandExample example = new PmsBrandExample();
example.createCriteria().andNameLike("%华为%").andSortGreaterThan(0);
example.setOrderByClause("sort desc");
brandMapper.selectByExample(example);
```

- `Example` → `List<Criteria>`（OR 组）→ `List<Criterion>`（AND 条件）
- `createCriteria()` 是 AND 组，`or()` 新增 OR 组
- `new PmsBrandExample()` 不设条件 = 查全部（`oredCriteria` 空 → 不生成 WHERE）

### 1.7 MyBatis Generator

```
generatorConfig.xml → 运行 Generator.main() → PmsBrand.java / PmsBrandExample.java / PmsBrandMapper.java / PmsBrandMapper.xml
```

```xml
<table tableName="pms_brand">
  <generatedKey column="id" sqlStatement="MySql" identity="true"/>
</table>
```

- 生成的文件不要手改；改 `generatorConfig.xml` 重跑
- `CommentGenerator` 重写 `addFieldComment()` 加 Javadoc + `@Schema`
- `UnmergeableXmlMappersPlugin`：重生成时覆盖 XML 而非合并
- CRUD 不够用 → XML 手写 SQL + 接口加方法

### 1.8 PageHelper

```java
PageHelper.startPage(pageNum, pageSize);
return brandMapper.selectByExample(new PmsBrandExample());
```

- `startPage` 存 `ThreadLocal`，MyBatis 拦截器给**紧接的查询**拼 `LIMIT ?, ?`；必须紧跟查询
- 自动执行 `COUNT(*)` 拿总数
- `CommonPage.restPage(list)` 从 `PageInfo` 提取 pageNum/pageSize/total/totalPage/list

### 1.9 主键回填

```xml
<selectKey keyProperty="id" order="AFTER" resultType="java.lang.Long">
  SELECT LAST_INSERT_ID()
</selectKey>
```

插入后把自增 id 回填到参数对象。

---

## 二、学习顺序

1. 动态 SQL（1.5）
2. Mapper ↔ XML（1.3）
3. resultMap（1.4）
4. Example（1.6）
5. PageHelper（1.8）
6. MBG（1.7）
7. 主键回填（1.9）
8. Controller 写法（第四节）
9. Spring Cache（5.2～5.4）
10. RedisService（5.8）
11. Spring Security + JWT（6.1～6.6）

---

## 三、MyBatis 自测

1. 给 `PmsBrandMapper.java` 加 `selectByName(String name)`，在 XML 里写 SQL
2. 用 Example 写："showStatus=1 且 sort 在 0~10，按 sort 倒序"
3. 打开 SQL 日志：

```yaml
logging:
  level:
    com.macro.mall.tiny.mbg.mapper: debug
```

4. Debug 跟一遍 `GET /brand/list`，看 `startPage` 前后的 SQL
5. `generatorConfig.xml` 加一张表，跑 `Generator.main()` 验证生成 4 个文件

---

## 四、Controller 写法

**只记"为什么"；完整骨架和操作步骤见 `README.md` 第四节第 7 步。**

- `@RestController` = `@Controller` + `@ResponseBody`
- `@RequiredArgsConstructor` + `final` 字段：依赖不可变、可单测、循环依赖启动即暴露；Spring 4.3+ 单构造器免 `@Autowired`（Java 8 + Boot 2.x 也支持；Boot 3.x/4.x 要求 Java 17）
- 返回写明泛型 `CommonResult<T>`；分页 `CommonResult<CommonPage<T>>`
- `count == 1` 用 early return
- `@PathVariable("id")`、`@RequestParam(name="...")` 显式写名称

### 4.1 Swagger

访问 `http://localhost:8080/swagger-ui.html` 和 `/v3/api-docs`（springdoc 自动注册）。

| 注解 | 位置 |
|---|---|
| `@Tag(name, description)` | Controller 类 |
| `@Operation(summary, description)` | Controller 方法 |
| `@Parameter(description)` | 方法参数 |
| `@Schema(description)` | 实体字段 |

- 注解包是 `io.swagger.v3.oas.annotations.*`（旧 `io.swagger.annotations.*` 不兼容 Boot 4）
- 实体字段描述来自数据库 COMMENT，由 `CommentGenerator` 生成 `@Schema`
- `application.yaml` 配 `springdoc.api-docs.version: OPENAPI_3_0`（兼容 APIPost / Apifox）

| 现象 | 处理 |
|---|---|
| `No enum constant ...ANT_PATH_MATCHER` | 删掉 `spring.mvc.pathmatch.matching-strategy` |
| `io.swagger.annotations` 找不到 | 换成 `io.swagger.v3.oas.annotations.*` |
| 字段描述为空 | 数据库加 COMMENT 后重跑 Generator |
| Example Value 看不到描述 | 切到 **Schema** 标签页 |
| 接口列表为空 | 查 `OpenApiConfig.packagesToScan` |

---

## 五、Redis

### 5.1 两种用途

| 用途 | 本质 | 项目实现 |
|---|---|---|
| 缓存加速 | 数据库结果的副本，丢了能回源 | `@Cacheable` 缓存品牌列表 |
| 数据存储 | Redis 就是数据的家，丢了就没了 | `RedisService` 存验证码 |

### 5.2 Spring Cache 注解

| 注解 | 方法后行为 |
|---|---|
| `@Cacheable` | 未命中才执行方法并写入缓存 |
| `@CacheEvict` | 方法成功返回后删除 key |
| `@CachePut` | 每次执行并更新（本项目未用） |

```java
@Cacheable(value = "brand", key = "'listAll'")      // brand::listAll
@GetMapping("/listAll")
public CommonResult<List<PmsBrand>> getBrandList() { ... }

@CacheEvict(value = "brand", key = "'listAll'")
@PostMapping("/create")
public CommonResult<PmsBrand> createBrand(...) { ... }
```

key = `value + "::" + key`。SpEL：`"'listAll'"` 固定字符串，`"#id"` 取方法参数；只写 `"listAll"` 会被当变量名报错。

### 5.3 读写流程

```
GET /brand/listAll
  → GET brand::listAll → 命中直接返回（方法体不执行）
                       → 未命中查库 + SET brand::listAll <JSON> EX 600

POST /brand/create|update|delete
  → 改库 → 方法成功返回 → DEL brand::listAll
```

写 + 删配对：任何改变 `listAll` 结果的写操作都清同一个 key。`@CacheEvict` 是**失效**而非精确更新。

### 5.4 配置与序列化

```xml
spring-boot-starter-data-redis   <!-- 客户端 -->
commons-pool2                     <!-- Lettuce 连接池 -->
spring-boot-starter-cache         <!-- @Cacheable -->
```

```yaml
spring:
  cache: { type: redis }
  data:
    redis:                        # Boot 3.1+/4.x 前缀；spring.redis.* 已废弃
      host: localhost
      port: 6379
      lettuce: { pool: { max-active: 8, max-idle: 8, min-idle: 0, max-wait: -1ms } }
```

`RedisConfig`：

- 用 `RedisCacheManagerBuilderCustomizer` 定制缓存；不要自己 new `RedisCacheManager`（会被自动配置覆盖）
- `GenericJacksonJsonRedisSerializer`（Jackson 3，`tools.jackson.*`）+ `enableUnsafeDefaultTyping()`：写入 `@class`，否则反序列化变 `LinkedHashMap` → `ClassCastException`
- `entryTtl(10min)` 兜底；启动类加 `@EnableCaching`

### 5.5 Lettuce 连接池

Lettuce 基于 Netty、线程安全，**默认不开连接池**；配了 `lettuce.pool.*` 才启用，此时必须有 `commons-pool2`，否则启动报找不到池实现。本项目属于演示配置。

| 参数 | 值 | 含义 |
|---|---|---|
| `max-active` | 8 | 最大活跃连接 |
| `max-idle` | 8 | 最大空闲 |
| `min-idle` | 0 | 最小空闲 |
| `max-wait` | -1ms | 取连接等待，负数无限 |

### 5.6 缓存一致性

| 场景 | 处理 |
|---|---|
| 漏加 `@CacheEvict` | 加写接口先想影响哪些 key |
| key 写错 | 抽常量，别硬编码 |
| 绕过接口直改数据库 | TTL 兜底 + `DEL key` + 禁止直改库 |
| 并发竞态 | TTL 兜底、延迟双删（了解） |

TTL 是最低成本兜底：即使漏删，脏数据最多存活 TTL 时长。

### 5.7 场景判断

读多写少 + 查询成本高 + 能容忍短暂不一致。

| 场景 | 用 Redis |
|---|---|
| listAll / 字典 / 分类 | ✅ 缓存 |
| 热点详情 | ✅ 缓存，`key="#id"` |
| 验证码 / Token / 计数 | ✅ 存储，不是缓存（见 5.8） |
| 分页 / 强一致性（余额） | ❌ |

### 5.8 RedisService 手动操作

`Controller → UmsMemberServiceImpl → RedisService → RedisTemplate → Redis`：手动 `set`/`expire`/`get`，不走 AOP，没有数据库可回源。

| 类型 | 方法 | 底层 |
|---|---|---|
| String | `set/get/del/expire/getExpire/hasKey/incr/decr` | `opsForValue()` |
| Hash | `hGet/hSet/hGetAll/hSetAll/hDel/hHasKey/hIncr/hDecr` | `opsForHash()` |
| Set | `sAdd/sMembers/sIsMember/sSize/sRemove` | `opsForSet()` |
| List | `lRange/lSize/lIndex/lPush/lPushAll/lRemove` | `opsForList()` |

实现细节：

- TTL 统一 `TimeUnit.SECONDS`；带 TTL 的重载是"先写再 expire"两步，非原子
- `decr`/`hDecr` = `increment(key, -delta)`；`lPush`/`lPushAll` 实际是 `rightPush`/`rightPushAll`
- 序列化复用 5.4 的配置：value 是带引号的 JSON 字符串（如 `"123456"`），`get` 回来要 `.toString()`

验证码：

```java
// 生成
String code = ...;                                    // Random 6 位数字
redisService.set(REDIS_KEY_PREFIX_AUTH_CODE + telephone, code);
redisService.expire(REDIS_KEY_PREFIX_AUTH_CODE + telephone, AUTH_CODE_EXPIRE_SECONDS);

// 校验
String real = redisService.get(REDIS_KEY_PREFIX_AUTH_CODE + telephone).toString();
boolean ok = authCode.equals(real);
```

```yaml
redis:
  key:
    prefix: { authCode: "portal:authCode:" }
    expire: { authCode: 120 }   # 秒
```

```java
@Value("${redis.key.prefix.authCode}") private String REDIS_KEY_PREFIX_AUTH_CODE;
@Value("${redis.key.expire.authCode}") private Long AUTH_CODE_EXPIRE_SECONDS;
```

key = `portal:authCode:<手机号>`；冒号分层便于按前缀筛选、批量删除。

| 现状 | 改法 |
|---|---|
| `set` + `expire` 非原子 | 用 `set(key, value, time)` |
| `get().toString()` 遇过期 key 会 NPE | 先判空 |
| 验证码明文返回 | 真实项目走短信网关 |
| `RedisServiceImpl` 用 `@Autowired` 字段注入 | 改构造器注入（见第四节） |
| 无限次尝试 | `incr` 计数 + TTL 锁定 |

### 5.9 工具与排查

- Redis Navigator / redis-cli：`KEYS *`、`GET brand::listAll`、`TTL brand::listAll`、`DEL brand::listAll`
- `ClassCastException` → 见 5.4 序列化
- 找不到池实现 → 见 5.5
- key 显示不存在 → 多半是 `@CacheEvict` 刚清过，刷新即可
- 注解不生效 → 缺 `spring-boot-starter-cache` 或 `@EnableCaching`

### 5.10 Redis 自测

1. `GET /sso/getAuthCode?telephone=13800138000`，在 Redis Navigator 看 `portal:authCode:...` 的 value 和 TTL（约 120s）
2. 用返回的验证码调 `POST /sso/verifyAuthCode`，看成功 / 失败响应
3. `DEL portal:authCode:13800138000` 后再校验 → 观察 NPE，自己加判空
4. 把 `set + expire` 改成 `set(key, code, ttl)` 一步写入
5. 调 `GET /brand/listAll` 两次，看第一次有"缓存未命中"日志、第二次没有
6. 调 `POST /brand/update/1`，看 key 被清后重建
7. Navicat 直改库，观察 TTL 到期前后的数据变化

---

## 六、Spring Security + JWT

### 6.1 先把两件事分开

| 概念 | 解决的问题 | 本项目落点 |
| --- | --- | --- |
| 认证（authentication） | 你是谁 | 登录换 token；过滤器解析 token 写入 `SecurityContext` |
| 授权（authorization） | 你能做什么 | `@PreAuthorize("hasAuthority('pms:brand:listAll')")` 比对权限标识 |

JWT 本身不做会话：token 里带用户名和过期时间并用密钥签名；服务端不存 token，每次请求重新验签。

### 6.2 文件地图

| 文件 | 职责 |
| --- | --- |
| `common/utils/JwtTokenUtil.java` | 签发 / 解析 / 校验 token（HS512） |
| `component/JwtAuthenticationTokenFilter.java` | 从请求头取 token，构造 `Authentication` 注入上下文 |
| `component/RestAuthenticationEntryPoint.java` | 未认证 → 401 JSON |
| `component/RestfulAccessDeniedHandler.java` | 权限不足 → 403 JSON |
| `config/SecurityConfig.java` | 过滤链：白名单、无状态、过滤器顺序、异常处理 |
| `config/MallSecurityConfig.java` | 提供 `UserDetailsService` Bean |
| `config/PasswordEncoderConfig.java` | 单独放 `PasswordEncoder` Bean，避免循环依赖 |
| `config/IgnoreUrlsConfig.java` | 绑定 `secure.ignored.urls` 白名单 |
| `domain/AdminUserDetails.java` | 实现 `UserDetails`，携带用户名 / 密码 / 权限列表 |
| `service/UmsAdminService.java` + `impl` | 内存用户、登录校验、签发 token |
| `controller/UmsAdminController.java` | `/admin/login`、`/admin/info`、`/admin/resourceList` |

### 6.3 两条完整调用链

登录换 token：

```
POST /admin/login  {"username":"admin","password":"123456"}
  → UmsAdminController.login()
    → UmsAdminServiceImpl.login()
      → getAdminByUsername()             // 当前是内存用户，不查 ums_admin 表
      → passwordEncoder.matches()        // 库里存的是 BCrypt 密文
      → jwtTokenUtil.generateToken()     // claims: sub=用户名, created=时间, exp=当前+604800s
  ← CommonResult.success("Bearer " + token)
```

后续请求鉴权：

```
GET /brand/listAll  +  Authorization: Bearer <token>
  → JwtAuthenticationTokenFilter（位于 UsernamePasswordAuthenticationFilter 之前）
    → 去掉 "Bearer " → JwtTokenUtil.getUserNameFromToken()
    → UserDetailsService.loadUserByUsername()   // MallSecurityConfig 提供
    → JwtTokenUtil.validateToken()              // 用户名一致 && 未过期
    → SecurityContextHolder.setAuthentication(new UsernamePasswordAuthenticationToken(...))
  → SecurityFilterChain.anyRequest().authenticated()
  → @PreAuthorize("hasAuthority('pms:brand:listAll')")
  → PmsBrandController.getBrandList()
```

### 6.4 配置与约定

```yaml
jwt:
  tokenHeader: Authorization
  secret: mySecret
  expiration: 604800          # 秒
  tokenHead: Bearer           # 代码里拼 " "，请求头为 Bearer <token>

secure:
  ignored:
    urls:
      - /admin/login          # 登录本身必须放行
      - /v3/api-docs/**
      - /swagger-ui/**
```

- 白名单前缀是 `secure.ignored`，Java 端 `@ConfigurationProperties(prefix = "secure.ignored")`，两边必须一致
- `tokenHead` 不带空格；由过滤器和 Controller 统一拼 `" "`，避免 `substring` 后 token 带前导空格
- `PasswordEncoder` 必须放在**无依赖**的 `PasswordEncoderConfig`：若放在 `SecurityConfig`，会形成
  `过滤器 → UserDetailsService → UmsAdminService → PasswordEncoder → SecurityConfig → 过滤器` 的循环依赖，启动直接失败
- Spring Boot 4 对应 Spring Security 7：`authorizeRequests()/antMatchers()/WebSecurityConfigurerAdapter` 已移除，
  用 `authorizeHttpRequests()` + `requestMatchers()`，方法级注解用 `@EnableMethodSecurity`

### 6.5 401 与 403

| 场景 | 处理器 | 响应 |
| --- | --- | --- |
| 无 token / token 失效 / 用户不存在 | `RestAuthenticationEntryPoint` | HTTP 401 + `CommonResult.failed(ResultCode.UNAUTHORIZED)` |
| token 有效但权限不足 | `RestfulAccessDeniedHandler` | HTTP 403 + `CommonResult.forbidden(...)` |

权限标识必须两边一致：`UmsAdminServiceImpl` 的 `authorityList` 与 `PmsBrandController` 的 `@PreAuthorize`
都用 `pms:brand:*`。写成 `brand:*` 会全量 403。

### 6.6 自测与踩坑

```bash
# 登录拿 token
curl -X POST http://localhost:8080/admin/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"admin\",\"password\":\"123456\"}"

# 带 token 访问；换 macro/123456 访问 /brand/list 应 403
curl http://localhost:8080/brand/listAll -H "Authorization: Bearer <token>"

# 不带 token 应 401
curl http://localhost:8080/brand/listAll
```

| 现象 | 原因 / 处理 |
| --- | --- |
| 启动报 `WebSecurityConfigurerAdapter` / `ExpressionUrlAuthorizationConfigurer` 找不到 | 换成 Security 7 的 Lambda DSL |
| 启动报循环依赖 | 把 `PasswordEncoder` 拆到独立配置类 |
| `NoClassDefFoundError: javax/xml/bind/DatatypeConverter` | jjwt 0.9.0 + Java 17 缺 JAXB，补 `javax.xml.bind:jaxb-api:2.3.1` |
| 登录也 401 | 白名单前缀写错、YAML 缩进错，或漏了 `/admin/login` |
| 所有接口 403 | `authorityList` 与 `@PreAuthorize` 的标识不一致 |
| `UserDetails` 实现类报未覆盖方法 | 方法名是 `getAuthorities()`，不是 `getAuthrities()` |
| token 里用户名解析为空 | 请求头是 `Bearer xxx`，不能把 `Bearer` 和 token 粘在一起 |

---

## 七、后续待补充

事务（`@Transactional` 传播行为 / 隔离级别 / 回滚规则）、MyBatis-Plus Wrapper、多表关联查询、Jedis vs Lettuce——项目暂未用到，遇到时再展开。
