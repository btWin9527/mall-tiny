---
description: mall-tiny 手写 Java 代码的强制风格：缩进、注解、注入、返回类型、命名、Swagger、日志；编写或修改 Controller/Service/Config 时必读
alwaysApply: true
enabled: true
---

# Java 代码风格（手写代码强制）

**唯一模板**：`controller/PmsBrandController.java` 与 `service/impl/PmsBrandServiceImpl.java`。生成代码及 `RedisServiceImpl`、`UmsMemberController` 不适用本规则的注入/返回约定。

## 格式

- 手写代码 **2 空格缩进**，K&R 大括号（左括号与声明同行）；MBG 生成代码保持原样 4 空格，不要格式化
- 行宽尽量 `< 120`；import 先 `com.macro.*` / 第三方，空行，再 `java.*`；Web 注解允许 `org.springframework.web.bind.annotation.*`
- 类 Javadoc 用中文描述；方法 / 字段注释简短；内联注释中文

## Controller

固定结构：

```java
@RestController
@RequiredArgsConstructor
@Tag(name = "XxxController", description = "xxx 管理")
@RequestMapping("/xxx")
public class XxxController {
  private static final Logger LOGGER = LoggerFactory.getLogger(XxxController.class);

  private final XxxService xxxService;

  @Operation(summary = "查询全部", description = "...")
  @GetMapping("/listAll")
  public CommonResult<List<Xxx>> listAll() { ... }
}
```

- 注入：`@RequiredArgsConstructor` + `private final` Service；**不要** `@Autowired` 字段注入，不要注入实现类
- HTTP 映射只用 `@GetMapping` / `@PostMapping`（删除也用 GET），不用 `@RequestMapping(method=...)`
- 返回必须写明泛型：`CommonResult<T>`、`CommonResult<CommonPage<T>>`、`CommonResult<Void>`；禁止裸 `CommonResult`
- 参数：`@RequestBody`、`@PathVariable("id")`、`@RequestParam(value="...", defaultValue="...")` 显式写名称；`@Parameter(description=...)` 放在参数注解之前
- 注解顺序：缓存注解 → `@Operation` → HTTP 映射
- Swagger 注解包 `io.swagger.v3.oas.annotations.*`（`@Tag` / `@Operation` / `@Parameter` / `@Schema`）
- 日志：写操作 `LOGGER.debug("...:{}", arg)`，读操作 `LOGGER.info`
- 增删改：`int count` 用 early return，`count == 1` 成功，失败 `CommonResult.failed("操作失败")`

## Service

- 接口放 `service/`，实现放 `service/impl/` 并加 `@Service`；用 `@RequiredArgsConstructor` + `private final` Mapper / Service
- 接口返回原始业务数据（实体 / `List` / `int` 行数），统一包装在 Controller
- 方法名业务动词开头：`listAllBrand` / `createBrand` / `updateBrand` / `deleteBrand` / `listBrand` / `getBrand`
- 分页：`PageHelper.startPage(pageNum, pageSize)` 后紧跟查询；`CommonPage.restPage(list)` 包装在 Controller
- 配置属性用 `@Value("${...}")` 注入到非 final 的 UPPER_SNAKE 字段

## 统一返回体

- `CommonResult` 只用工厂方法：`success(T)` / `success(T, String)` / `failed(String)` / `failed()` / `validateFailed()` 等，不要 `new`
- `CommonPage.restPage(List<T>)` 是分页唯一包装入口
- 状态码枚举 `ResultCode`：`SUCCESS(200)` / `FAILED(500)` / `VALIDATE_FAILED(404)` / `UNAUTHORIZED(401)` / `FORBIDDEN(403)`

## 禁止模仿

- `RedisServiceImpl` 的 `@Autowired` 非 final 字段注入
- `UmsMemberController` / `UmsMemberService` 的裸 `CommonResult`、无 Logger、注解顺序
- `mbg/` 下任何文件（见 `mbg-generated-code.md`）
