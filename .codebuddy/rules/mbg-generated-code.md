---
description: MyBatis Generator 生成文件的边界与重生成流程；修改 mbg/model、mbg/mapper 或 PmsBrandMapper.xml、新增数据库表时参考
alwaysApply: false
enabled: true
---

# MBG 生成代码

## 禁止手改

- `src/main/java/com/macro/mall/tiny/mbg/model/*.java`（`PmsBrand`、`PmsBrandExample`）
- `src/main/java/com/macro/mall/tiny/mbg/mapper/*.java`
- `src/main/resources/com/macro/mall/tiny/mbg/mapper/*.xml`

生成代码是 4 空格缩进、显式 getter/setter，与手写代码的 2 空格风格不同，不要去格式化它。

## 修改方式

改 `src/main/resources/generatorConfig.xml` → 在 IDE 运行 `com.macro.mall.tiny.mbg.Generator.main()` 重生成。新增表：复制 `<table>` 配置改 `tableName` 并加 `generatedKey`。

## 约定

- `targetProject` 写 `src/main/java` / `src/main/resources`（相对模块根），不要带项目目录名前缀
- `UnmergeableXmlMappersPlugin`：重生成时覆盖 XML 而非合并
- `CommentGenerator` 继承 `DefaultCommentGenerator`，重写 `addFieldComment()` 把数据库字段 COMMENT 写成 Javadoc + `@Schema`；新增字段先在数据库写 COMMENT
- `Generator` 配置 `overwrite=true`，重跑前确认生成目录没有需要保留的手工改动
- 生成前保证工程能编译通过；`generatorConfig.xml` 的 `commentGenerator` 使用自定义 `CommentGenerator`，不要改成默认实现
