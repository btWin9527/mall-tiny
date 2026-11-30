---
description: 在 mall-tiny 新增一组后端接口的步骤（建表、MBG 生成、Service、Controller、验证）；用户要求新增接口、CRUD、分页时参考
alwaysApply: false
enabled: true
---

# 新增一组接口

完整说明见 `README.md` 第四节，这里只列要点和易踩的坑。

## 有数据库表的接口

1. 建表并给字段写 COMMENT：实体注释和 Swagger `@Schema` 都来自这里
2. `generatorConfig.xml` 复制 `<table>` 改 `tableName`，加 `generatedKey`；`targetProject` 写相对模块根的 `src/main/java` / `src/main/resources`，不要带项目名前缀
3. **先 `mvn clean compile` 通过**再跑 `Generator.main()`：提前写引用新实体的 Controller / Service 会导致编译失败
4. 生成 4 个文件（实体、`Example`、Mapper 接口、Mapper XML）后再次编译
5. 写 `XxxService` → `XxxServiceImpl` → `XxxController`，严格套用 `java-code-style.md`
6. `mvn spring-boot:run`，用 Swagger UI 或 curl 验证

## 无数据库表的接口（如验证码）

跳过建表和 MBG，从写 Service 开始；Service 依赖 `RedisService` 而不是 Mapper。见 `redis-usage.md`。

## 排查

| 现象 | 处理 |
| --- | --- |
| `No qualifying bean ...Mapper` | 检查 `MyBatisConfig` 的 `@MapperScan` 包名 |
| 启动找不到 Mapper XML | 检查 `application.yaml` 的 `mapper-locations` |
| Spring Boot 4 依赖找不到 | `web` → `webmvc`、`aop` → `aspectj`、Druid 用 `druid-spring-boot-4-starter` |
| IDE 看不到 Lombok get/set | 安装 Lombok 插件并开启 annotation processing（Maven 编译不受影响） |
