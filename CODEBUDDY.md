# mall-tiny 项目说明

Spring Boot 4 + Java 17 + MyBatis + Redis 的学习型商城后台。包名根 `com.macro.mall.tiny`，数据库 `mall_tiny`，目前只有 `pms_brand` 一张业务表。

## 版本基线（写代码前先对齐）

- Spring Boot `4.2.0`，Java `17`；starter 名是 `spring-boot-starter-webmvc` / `spring-boot-starter-aspectj` / `druid-spring-boot-4-starter`
- springdoc-openapi `3.2.1`；Swagger 注解只用 `io.swagger.v3.oas.annotations.*`，不用 springfox 的 `io.swagger.annotations.*`
- Redis 配置前缀 `spring.data.redis.*`；序列化用 Jackson 3 的 `GenericJacksonJsonRedisSerializer`（不是 `Jackson2*`）
- PageHelper `4.1.1`、MyBatis Generator `1.4.2`、Hutool `5.8.40`

## 目录现状

- **有代码**：`common/api`、`config`、`controller`、`service`、`service/impl`、`mbg`（手写 `Generator`/`CommentGenerator`）、`mbg/model` + `mbg/mapper`（MBG 生成）、资源目录下的 `mbg/mapper/*.xml`
- **空目录（历史遗留，不要往里加代码）**：`src/main/java/.../component`、`dao`、`dto`，以及 `src/main/resources/dao`。`MyBatisConfig` 仍扫描空 `dao` 包，属历史残留
- 当前两组接口：`/brand`（品牌 CRUD + 分页 + Spring Cache）、`/sso`（验证码，手动 Redis）

## 代码风格基准（重要）

手写代码一律以 `controller/PmsBrandController.java` + `service/impl/PmsBrandServiceImpl.java` 为模板：2 空格缩进、构造器注入、中文 Javadoc、`CommonResult<T>` 泛型、Swagger v3 注解。

**不要作为模板**：

- `service/impl/RedisServiceImpl.java`：`@Autowired` 字段注入，历史遗留
- `controller/UmsMemberController.java`、`service/UmsMemberService.java`：裸 `CommonResult`、无 Logger、注解顺序不同
- `mbg/` 下的 `PmsBrand*.java` 与 `PmsBrandMapper.xml`：MBG 自动生成，4 空格缩进，禁止手改

完整约束见 `.codebuddy/rules/java-code-style.md`（每次对话必读）。

## 常用命令

```bash
mvn clean compile          # 编译；MBG 生成之前必须先通过
mvn spring-boot:run        # 启动，端口 8080
```

代码生成：在 IDE 运行 `com.macro.mall.tiny.mbg.Generator.main()`；Swagger UI 在 `http://localhost:8080/swagger-ui.html`。

## 文档分工

- `README.md`：项目说明、技术栈、目录结构、第四节「如何开发一组新接口」
- `study.md`：知识点笔记，示例优先，同一知识点只讲一次

新增知识写 `study.md`；只有目录、技术栈版本或接口流程变化时才改 `README.md`。

## 规则索引

- 必加载：`.codebuddy/rules/java-code-style.md`
- 按需加载：`.codebuddy/rules/new-api-workflow.md`、`redis-usage.md`、`mbg-generated-code.md`、`docs-conventions.md`
