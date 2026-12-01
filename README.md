# mall-tiny

一个用于学习「Spring Boot + MyBatis + Redis」后端开发的最小商城后台项目。当前已实现三组接口：

- **品牌管理**（`PmsBrand`）：CRUD + 分页，用 Spring Cache 注解缓存列表，方法级 `@PreAuthorize` 鉴权
- **会员验证码**（`UmsMember`）：验证码生成与校验，用 `RedisService` 手动存取 Redis
- **后台登录**（`UmsAdmin`）：`/admin/login` 签发 JWT，`/admin/info` 查看当前用户，`/admin/resourceList` 查看权限资源列表

前两组接口可作为新增业务接口的模板。知识类笔记（MyBatis、Swagger、Redis、Spring Security + JWT）见 `study.md`。

## 一、技术栈

| 层次 | 技术 / 版本 | 说明 |
| --- | --- | --- |
| 基础框架 | Spring Boot 4.2.0 | 父 POM 统一管理依赖版本 |
| 语言 | Java 17 | `java.version=17` |
| Web | Spring MVC（`spring-boot-starter-webmvc`） | Spring Boot 4 中 starter 名称已变更 |
| 持久层 | MyBatis + PageHelper 4.1.1 | Mapper 由 MBG 生成；PageHelper 做物理分页 |
| 连接池 | Druid 1.2.28（`druid-spring-boot-4-starter`） | 适配 Spring Boot 4 的 starter |
| 代码生成 | MyBatis Generator 1.4.2 | 根据数据库表生成实体、Mapper 接口和 XML |
| API 文档 | springdoc-openapi 3.2.1 | 自动生成 OpenAPI 3.0 文档与 Swagger UI |
| Redis | `spring-boot-starter-data-redis` + `starter-cache` + `commons-pool2` | Spring Cache 注解缓存品牌列表；`RedisService` 手动存验证码 |
| 安全 | Spring Security 7.2.0 + jjwt 0.9.0 + `jaxb-api` 2.3.1 | JWT 无状态认证 + 方法级授权（`@PreAuthorize`） |
| 工具库 | Lombok、Hutool 5.8.40 | Lombok 简化 get/set，Hutool 通用工具 |
| 数据库 | MySQL 8 | 数据库名 `mall_tiny` |
| 构建 | Maven（或项目自带 `mvnw`） | 也可在 IDE 中直接运行 |

## 二、环境准备

1. JDK 17、Maven 3.x（或使用项目根目录的 `mvnw`）。
2. MySQL 中创建数据库 `mall_tiny`，并导入 `pms_brand` 表；给表中字段写 COMMENT，生成实体时会自动变成字段注释。
3. 本地启动 Redis（默认 `localhost:6379`，无密码），品牌缓存和验证码都依赖它。
4. 确认两处数据库配置一致：
   - `src/main/resources/application.yaml`（运行时使用）
   - `src/main/resources/generator.properties`（代码生成时使用）
   
   当前均为：`localhost:3306/mall_tiny`，账号 `root`，密码 `root123`。
5. 验证码的 key 前缀与有效期在 `application.yaml` 的 `redis.key.*` 配置，当前为 `portal:authCode:` + 120 秒。
6. 登录用户目前写死在内存：`admin` / `macro`，密码均为 `123456`；JWT 密钥与白名单在 `application.yaml` 的 `jwt.*` / `secure.ignored.*`。

## 三、目录结构与文件作用

```
mall-tiny/
├── pom.xml                                   # 依赖、版本属性、编译插件配置
├── mvnw / mvnw.cmd / .mvn/                   # Maven Wrapper，无 Maven 时也能构建
├── src/main/java/com/macro/mall/tiny/
│   ├── MallTinyApplication.java            # 启动类，组件扫描根包 + @EnableCaching
│   ├── common/api/
│   │   ├── CommonResult.java                 # 统一接口返回体（success/failed 工厂方法）
│   │   ├── CommonPage.java                   # 统一分页返回体（配合 PageHelper）
│   │   ├── IErrorCode.java                   # 状态码接口
│   │   └── ResultCode.java                   # 全局状态码枚举
│   ├── common/utils/
│   │   └── JwtTokenUtil.java                 # JWT 签发与校验
│   ├── component/
│   │   ├── JwtAuthenticationTokenFilter.java # 解析 token 并写入 SecurityContext
│   │   ├── RestAuthenticationEntryPoint.java # 未认证返回 401
│   │   └── RestfulAccessDeniedHandler.java   # 权限不足返回 403
│   ├── config/
│   │   ├── MyBatisConfig.java                # @MapperScan 扫描 Mapper 接口
│   │   ├── OpenApiConfig.java                # OpenAPI 文档配置（文档信息 + 扫描包）
│   │   ├── RedisConfig.java                  # RedisTemplate 序列化 + Spring Cache TTL 定制
│   │   ├── SecurityConfig.java               # Spring Security 过滤链（白名单、无状态、JWT 过滤器）
│   │   ├── MallSecurityConfig.java           # 提供 UserDetailsService
│   │   ├── PasswordEncoderConfig.java        # 提供 PasswordEncoder（独立配置避免循环依赖）
│   │   └── IgnoreUrlsConfig.java             # 绑定 secure.ignored.urls 白名单
│   ├── controller/
│   │   ├── PmsBrandController.java           # 品牌接口层（CRUD 模板，含 @Cacheable/@CacheEvict/@PreAuthorize）
│   │   ├── UmsMemberController.java          # 会员接口层（/sso 验证码获取与校验）
│   │   └── UmsAdminController.java           # 后台登录接口层（/admin/login、/admin/info）
│   ├── domain/
│   │   ├── AdminUserDetails.java             # Spring Security 用户主体
│   │   └── UmsResource.java                  # 权限标识与 URL 对应关系
│   ├── service/
│   │   ├── PmsBrandService.java              # 品牌业务接口
│   │   ├── RedisService.java                 # Redis 操作接口（String/Hash/Set/List，可单独控制 TTL）
│   │   ├── UmsMemberService.java             # 会员业务接口（验证码生成/校验）
│   │   ├── UmsAdminService.java              # 后台用户登录业务接口
│   │   └── impl/
│   │       ├── PmsBrandServiceImpl.java      # 品牌业务实现，调用 Mapper
│   │       ├── RedisServiceImpl.java         # RedisService 实现，基于 RedisTemplate 的 opsForXxx
│   │       ├── UmsMemberServiceImpl.java     # 会员业务实现，调用 RedisService 存取验证码
│   │       └── UmsAdminServiceImpl.java      # 后台用户实现（内存用户 + BCrypt + JWT 签发）
│   └── mbg/
│       ├── Generator.java                    # 手写：运行 MyBatis Generator 的入口
│       ├── CommentGenerator.java             # 手写：把数据库字段注释写进实体
│       ├── model/                            # 自动生成：PmsBrand、PmsBrandExample
│       └── mapper/                           # 自动生成：PmsBrandMapper 接口
├── src/main/resources/
│   ├── application.yaml                      # 端口、数据源、MyBatis、Redis、springdoc 配置
│   ├── generator.properties                  # MBG 连接数据库的参数
│   ├── generatorConfig.xml                   # MBG 规则：表、包名、输出目录、插件
│   └── com/macro/mall/tiny/mbg/mapper/
│       └── PmsBrandMapper.xml                # 自动生成：SQL 映射文件
└── src/test/java/com/macro/mall/tiny/
    └── MallTinyApplicationTests.java       # Spring Boot 上下文加载测试
```

> `mbg/model/`、`mbg/mapper/` 下的 Java 文件和 `resources/.../mapper/*.xml` 是 MBG **自动生成**的，不要手工修改；需要调整时改 `generatorConfig.xml` 后重新生成。

## 四、如何开发一组新接口（按步骤来）

下面以「品牌」为例。第一次写 Controller 时容易“少哪个补哪个”，按这个顺序做就不会乱。

### 第 1 步：先建数据库表

在 `mall_tiny` 中建表，并给字段写 COMMENT。实体字段注释就来自这里。

### 第 2 步：配置代码生成

在 `generatorConfig.xml` 中复制一段 `<table>` 配置，改 `tableName`：

```xml
<table tableName="pms_brand">
    <generatedKey column="id" sqlStatement="MySql" identity="true"/>
</table>
```

`targetProject` 写 `src/main/java` / `src/main/resources`（相对模块根目录），不要带项目目录名前缀。

### 第 3 步：让工程先能编译

**关键**：生成实体之前，不要提前写引用新实体的 Controller / Service，否则 `Generator` 还没跑起来，工程就因找不到类而编译失败。先保证 `mvn clean compile` 通过。

### 第 4 步：运行 Generator

从模块根目录运行 `com.macro.mall.tiny.mbg.Generator` 的 `main()`（IDE 中右键 Run，或命令行执行）。会从数据库生成 4 个文件：

- `mbg/model/Xxx.java`：实体
- `mbg/model/XxxExample.java`：条件对象
- `mbg/mapper/XxxMapper.java`：Mapper 接口
- `resources/com/macro/mall/tiny/mbg/mapper/XxxMapper.xml`：SQL 映射

生成后先 `mvn clean compile` 确认通过。

### 第 5 步：写 Service 接口

在 `service` 包下新建 `XxxService.java`，声明业务方法，例如 `listAll()`、`create()`、`update()`、`delete()`、`getById()`。返回类型用实体 / `List<实体>`；分页方法返回 `List<实体>` 并接收 `pageNum`、`pageSize`。

### 第 6 步：写 Service 实现

在 `service/impl` 包下新建 `XxxServiceImpl.java`：

- 类上加 `@Service`
- 用构造器注入：`@RequiredArgsConstructor` + `private final XxxMapper xxxMapper`（不用 `@Autowired` 字段注入，理由见 `study.md` 4.1）
- 实现接口的全部方法并加 `@Override`
- 分页方法先调用 `PageHelper.startPage(pageNum, pageSize)`，再紧跟查询
- 增删改直接用 Mapper 的 `insert` / `updateByPrimaryKey` / `deleteByPrimaryKey`，返回受影响行数

### 第 7 步：写 Controller

在 `controller` 包下新建 `XxxController.java`，参照 `PmsBrandController`：

- 类上加 `@RestController`（= `@Controller` + `@ResponseBody`，纯 API 无需再在每个方法上加 `@ResponseBody`）、`@RequestMapping("/xxx")`
- 用 **构造器注入**：`@RequiredArgsConstructor` + `private final XxxService xxxService`（不要注入实现类，不用 `@Autowired` 字段注入）
- 用 `@GetMapping` / `@PostMapping` 定义方法与路径（不用 `@RequestMapping(method=...)`）
- 统一返回 `CommonResult<T>`（写明泛型）；分页返回 `CommonResult<CommonPage<T>>`，用 `CommonPage.restPage(list)` 包装
- 增删改以「受影响行数 == 1」判断成功，用 early return 写法，失败用 `CommonResult.failed("操作失败")`
- 类上加 `@Tag(name="...", description="...")`；方法上加 `@Operation(summary="...", description="...")`；query/path 参数加 `@Parameter(description="...")` —— 这些注解只影响 API 文档，不影响运行逻辑

**标准骨架**（后续 Controller 照此写）：

```java
@RestController
@RequiredArgsConstructor
@Tag(name = "XxxController", description = "xxx 管理")
@RequestMapping("/xxx")
public class XxxController {
  private static final Logger LOGGER = LoggerFactory.getLogger(XxxController.class);

  private final XxxService xxxService;   // final + @RequiredArgsConstructor = 构造器注入

  @Operation(summary = "...", description = "...")
  @GetMapping("/list")
  public CommonResult<List<Xxx>> list() { ... }

  @Operation(summary = "...")
  @PostMapping("/create")
  public CommonResult<Xxx> create(@RequestBody Xxx xx) { ... }
}
```

### 第 8 步：启动并验证

```bash
mvn spring-boot:run
```

然后用浏览器或 Postman 请求接口，例如：

```bash
curl http://localhost:8080/brand/listAll
curl "http://localhost:8080/brand/list?pageNum=1&pageSize=3"
curl http://localhost:8080/brand/1
curl "http://localhost:8080/sso/getAuthCode?telephone=13800138000"
```

### 第 9 步：出问题时按这个清单排查

| 现象 | 原因 / 处理 |
| --- | --- |
| `找不到符号 CommonResult` | Controller 缺 `import com.macro.mall.tiny.common.api.CommonResult;` |
| `No qualifying bean of type ...Mapper` | `MyBatisConfig` 必须是 `@Configuration`，且 `@MapperScan` 包名是 `com.macro.mall.tiny.*` |
| `The specified target project directory ... does not exist` | `generatorConfig.xml` 的 `targetProject` 写成了带模块名前缀的路径 |
| IDE 提示 `addFieldComment` 无法 @Override | Maven 索引未刷新；当前 MBG 1.4.2 有该方法，Reload Maven 即可 |
| 启动报找不到 Mapper /XML | 检查 `application.yaml` 的 `mapper-locations` 与生成 XML 的路径 |
| Spring Boot 4 依赖找不到 | starter 名称已变：`aop` → `aspectj`、`web` → `webmvc`、Druid 用 `druid-spring-boot-4-starter` |
| IDE 看不到 Lombok 生成的 get/set | 安装 Lombok 插件并开启 annotation processing；Maven 编译不受影响 |
| Swagger 相关报错 | 见 `study.md` 第四节 4.5 的排查清单（旧注解包名、ANT_PATH_MATCHER 残留等） |
| 验证码校验报空指针 | Redis key 已过期，`get()` 返回 null 后直接 `.toString()`；先判空，详见 `study.md` 6.5 |

### 参考示例：项目里现有的两组接口

| 示例 | 路径 | 依赖 | 适用场景 |
| --- | --- | --- | --- |
| `PmsBrandController` | `/brand` | MySQL + MBG + Service + Spring Cache | 有数据库表的 CRUD / 分页 |
| `UmsMemberController` | `/sso` | `RedisService`（无数据库表） | 验证码、Token 等 Redis 数据操作 |

`UmsMemberController` 的两个接口：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/sso/getAuthCode?telephone=138...` | 生成 6 位验证码，`SET portal:authCode:<手机号>` + `EXPIRE 120s` |
| POST | `/sso/verifyAuthCode?telephone=...&authCode=...` | `GET` 出验证码比对，返回 `CommonResult` |

新增「无需数据库表」的接口时，可跳过第 1～4 步（建表 / 代码生成），从第 5 步开始写 Service；Service 依赖 `RedisService` 而不是 Mapper。
