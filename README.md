# mall-tiny

一个用于学习「Spring Boot + MyBatis」后端开发的最小商城后台项目。当前已实现品牌管理（PmsBrand）的一组 CRUD + 分页接口，可以作为后续新增接口的模板。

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
| 工具库 | Lombok、Hutool 5.8.40 | Lombok 简化 get/set，Hutool 通用工具 |
| 数据库 | MySQL 8 | 数据库名 `mall_tiny` |
| 构建 | Maven（或项目自带 `mvnw`） | 也可在 IDE 中直接运行 |

## 二、环境准备

1. JDK 17、Maven 3.x（或使用项目根目录的 `mvnw`）。
2. MySQL 中创建数据库 `mall_tiny`，并导入 `pms_brand` 表；给表中字段写 COMMENT，生成实体时会自动变成字段注释。
3. 确认两处数据库配置一致：
   - `src/main/resources/application.yaml`（运行时使用）
   - `src/main/resources/generator.properties`（代码生成时使用）
   
   当前均为：`localhost:3306/mall_tiny`，账号 `root`，密码 `root123`。

## 三、目录结构与文件作用

```
mall-tiny/
├── pom.xml                                   # 依赖、版本属性、编译插件配置
├── mvnw / mvnw.cmd / .mvn/                   # Maven Wrapper，无 Maven 时也能构建
├── src/main/java/com/macro/mall/tiny/
│   ├── MallTinyApplication.java            # 启动类，组件扫描根包
│   ├── common/api/
│   │   ├── CommonResult.java                 # 统一接口返回体（success/failed 工厂方法）
│   │   ├── CommonPage.java                   # 统一分页返回体（配合 PageHelper）
│   │   ├── IErrorCode.java                   # 状态码接口
│   │   └── ResultCode.java                   # 全局状态码枚举
│   ├── config/
│   │   ├── MyBatisConfig.java                # @MapperScan 扫描 Mapper 接口
│   │   └── Swagger2Config.java               # OpenAPI 文档配置（文档信息 + 扫描包）
│   ├── controller/
│   │   └── PmsBrandController.java           # 品牌接口层（新增接口的参考模板）
│   ├── service/
│   │   ├── PmsBrandService.java              # 品牌业务接口
│   │   └── impl/
│   │       └── PmsBrandServiceImpl.java      # 品牌业务实现，调用 Mapper
│   └── mbg/
│       ├── Generator.java                    # 手写：运行 MyBatis Generator 的入口
│       ├── CommentGenerator.java             # 手写：把数据库字段注释写进实体
│       ├── model/                            # 自动生成：PmsBrand、PmsBrandExample
│       └── mapper/                           # 自动生成：PmsBrandMapper 接口
├── src/main/resources/
│   ├── application.yaml                      # 端口、数据源、MyBatis、springdoc 版本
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
- 用 `@Autowired` 注入生成的 Mapper
- 实现接口的全部方法并加 `@Override`
- 分页方法先调用 `PageHelper.startPage(pageNum, pageSize)`，再紧跟查询
- 增删改直接用 Mapper 的 `insert` / `updateByPrimaryKey` / `deleteByPrimaryKey`，返回受影响行数

### 第 7 步：写 Controller

在 `controller` 包下新建 `XxxController.java`，参照 `PmsBrandController`：

- 类上加 `@Controller`、`@RequestMapping("/xxx")`
- 用 `@Autowired` 注入 Service 接口（不要注入实现类）
- 方法上加 `@RequestMapping(value="...", method=RequestMethod.GET/POST)` + `@ResponseBody`
- 统一返回 `CommonResult`；分页返回 `CommonResult<CommonPage<T>>`，用 `CommonPage.restPage(list)` 包装
- 增删改以「受影响行数 == 1」判断成功，失败用 `CommonResult.failed("操作失败")`
- 类上加 `@Tag(name="...", description="...")`；方法上加 `@Operation(summary="...", description="...")`；query/path 参数加 `@Parameter(description="...")` —— 这些注解只影响 API 文档，不影响运行逻辑

### 第 8 步：启动并验证

```bash
mvn spring-boot:run
```

然后用浏览器或 Postman 请求接口，例如：

```bash
curl http://localhost:8080/brand/listAll
curl "http://localhost:8080/brand/list?pageNum=1&pageSize=3"
curl http://localhost:8080/brand/1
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
| Swagger 相关报错 | 见第六节的排查清单（旧注解包名、ANT_PATH_MATCHER 残留等） |

## 五、当前已实现的接口

基础路径：`http://localhost:8080/brand`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/listAll` | 查询全部品牌 |
| POST | `/create` | 新增品牌（请求体为 JSON） |
| POST | `/update/{id}` | 按主键更新品牌 |
| GET | `/delete/{id}` | 按主键删除品牌 |
| GET | `/list?pageNum=1&pageSize=3` | 分页查询，返回 `CommonPage` |
| GET | `/{id}` | 按主键查询单个品牌 |

返回示例：

```json
{"code":200,"data":[...],"message":"操作成功"}
```

## 六、Swagger / OpenAPI 接口文档

项目集成了 **springdoc-openapi**，代码即文档：接口和字段的注解会被自动扫描，生成 OpenAPI 文档和 Swagger UI，**无需手写文档**。

### 6.1 访问地址

启动应用后：

| 用途 | 地址 |
| --- | --- |
| Swagger UI（可视化文档、在线调试） | `http://localhost:8080/swagger-ui.html` |
| OpenAPI 3.0 JSON（供 APIPost / Apifox 导入） | `http://localhost:8080/v3/api-docs` |

这两个端点由 springdoc 依赖自动注册，不是项目手写的代码。`server.port` 决定端口；路径可用 `springdoc.api-docs.path` 修改。

### 6.2 相关配置与代码

- **`pom.xml`**：`springdoc-openapi-starter-webmvc-ui:3.2.1`（版本属性 `springdoc.version`）
- **`application.yaml`**：

```yaml
springdoc:
  api-docs:
    version: OPENAPI_3_0   # 输出 OpenAPI 3.0.x；默认 3.1，APIPost/Apifox 只认 3.0
```

- **`Swagger2Config.java`**：`OpenAPI` bean 定义标题/描述/联系人/版本；`GroupedOpenApi` bean 限定只扫描 `com.macro.mall.tiny.controller` 包
- **运行时配置见 `application.yaml`**：`server.port=8080`

### 6.3 文档注解怎么用

所有注解都来自 `io.swagger.v3.oas.annotations.*`（**不要**用旧的 `io.swagger.annotations.*`，那是 springfox 的，Spring Boot 4 不兼容）：

| 注解 | 加在哪 | 作用 |
| --- | --- | --- |
| `@Tag(name, description)` | Controller 类 | 接口分组名称与说明 |
| `@Operation(summary, description)` | Controller 方法 | 接口的摘要与详细说明 |
| `@Parameter(description)` | 方法参数 | query / path 参数的说明 |
| `@Schema(description)` | 实体类字段 | 请求体 / 响应体字段的说明 |

`PmsBrandController` 已完整使用了前三种；`CommonResult`、`CommonPage` 和 MBG 生成的 `PmsBrand` 字段使用了 `@Schema`，所以请求参数和响应体的每个字段都有中文描述。

### 6.4 实体字段描述由 MBG 自动生成

`PmsBrand` 是 MBG 自动生成的，直接改会被覆盖。描述写在**数据库的字段 COMMENT** 里，由 `CommentGenerator` 在生成时自动加上 `@Schema`：

```java
// 数据库字段 first_letter 的 COMMENT 是「首字母」，生成结果：
/**
 * 首字母
 */
@Schema(description = "首字母")
private String firstLetter;
```

因此新增字段时：先在数据库给字段写 COMMENT → 跑 `Generator.main()` → 文档描述自动带上。**没有 COMMENT 的字段不会生成 `@Schema`，文档里就是空的。**

### 6.5 导入到 APIPost / Apifox

拿到 `http://localhost:8080/v3/api-docs` 的 JSON，在 APIPost / Apifox 里用「导入 → Swagger/OpenAPI」即可。导入后请求参数、响应体的字段描述都会带过去。

> 注意：当前版本输出的是 OpenAPI 3.0.x，若改回 3.1 部分工具可能无法识别。

### 6.6 排查清单

| 现象 | 原因 / 处理 |
| --- | --- |
| 启动报 `No enum constant ...ANT_PATH_MATCHER` | `application.yaml` 残留了 springfox 时代的 `spring.mvc.pathmatch.matching-strategy: ANT_PATH_MATCHER`，删除即可 |
| 编译报 `程序包 io.swagger.annotations 不存在` | 用了旧 springfox 注解；换成 `io.swagger.v3.oas.annotations.*`（`@Api`→`@Tag`、`@ApiOperation`→`@Operation`） |
| 响应字段描述为空 | 该字段在数据库没有 COMMENT，或实体类没加 `@Schema`（自动生成的实体靠 `CommentGenerator`） |
| Swagger UI 里"Example Value"看不到描述 | 这是正常现象，切到旁边的 **Schema** 标签页才显示字段描述 |
| 接口列表是空的 | 检查 `Swagger2Config` 的 `GroupedOpenApi.packagesToScan` 是否覆盖了 Controller 所在包 |

## 七、开发约定速记

1. 包名统一 `com.macro.mall.tiny`，Controller / Service / Config 都放在它下面。
2. Controller 只调用 Service，不直接调用 Mapper。
3. Service 接口放 `service`，实现类放 `service.impl` 并加 `@Service`。
4. 所有接口统一返回 `CommonResult`；分页统一 `CommonResult<CommonPage<T>>`。
5. 自动生成的文件不要手改，改配置重新生成。
6. 新增一组接口时严格按第四节的第 1～8 步走，避免“少哪个补哪个”。
7. 新接口必须加 Swagger 注解（`@Tag`、`@Operation`、`@Parameter`）；实体字段的描述来自数据库 COMMENT，由 MBG 自动生成 `@Schema`。
8. API 文档注解统一用 `io.swagger.v3.oas.annotations.*`（springdoc），不要用旧的 `io.swagger.annotations.*`（springfox）。
