# 学习清单

> 本文件用于记录后续需要补充学习的知识点。
>
> **已掌握**：Java 基础、Spring Boot 基础操作
> **待学习**：MyBatis 相关（当前项目使用）
> **后续待补**：（遇到新的知识盲区时继续追加）

---

## 一、MyBatis 学习路线（当前项目）

### 1.1 先建立整体认知

MyBatis 是一个 **ORM（对象关系映射）框架**，本质是对 JDBC 的封装，做的事就一件：

> 把 Java 对象 ↔ 数据库表记录 互相转换，帮你省掉手写 JDBC 的 Connection/PreparedStatement/ResultSet 模板代码。

需要理解的核心角色：

| 概念 | 作用 | 类比 |
|---|---|---|
| `SqlSessionFactory` | 会话工厂，Spring Boot 启动时自动创建 | 连接池的入口 |
| `SqlSession` | 一次数据库会话 | 一次 JDBC 连接 |
| Mapper 接口 | 你调用的 Java 接口 | DAO |
| Mapper XML | 写 SQL 的地方 | SQL 模板 |
| 实体类（POJO） | 表记录对应的 Java 对象 | `PmsBrand` |

本项目里**不需要手动创建** `SqlSessionFactory`——`pagehelper-spring-boot-starter` 传递依赖了 `mybatis-spring-boot-starter`，Spring Boot 自动配置好了。

### 1.2 项目中的 MyBatis 文件地图

先把这些文件对应起来，后面学每个知识点都能找到落点：

```
src/main/resources/
├── generator.properties          # MBG 生成时的数据库连接配置
├── generatorConfig.xml           # MBG 生成规则（生成哪些文件、放哪里）
├── application.yaml              # 运行时配置：datasource + mybatis.mapper-locations
└── com/macro/mall/tiny/mbg/mapper/
    └── PmsBrandMapper.xml         # SQL 都写在这里（namespace 指向 Mapper 接口）

src/main/java/com/macro/mall/tiny/
├── mbg/
│   ├── Generator.java            # MBG 启动类（main 方法跑一次生成代码）
│   ├── CommentGenerator.java     # 自定义生成规则（字段注释 + @Schema）
│   ├── mapper/
│   │   └── PmsBrandMapper.java   # Mapper 接口（方法声明）
│   └── model/
│       ├── PmsBrand.java         # 实体类（表 pms_brand 的映射）
│       └── PmsBrandExample.java  # 条件类（拼 WHERE 条件的，MBG 特色）
└── service/impl/
    └── PmsBrandServiceImpl.java  # 业务层，调用 Mapper 方法
```

**调用链路**（以查询全部为例）：

```
Controller.getBrandList()
  → Service.listAllBrand()
    → brandMapper.selectByExample(new PmsBrandExample())   ← Mapper 接口方法
      → PmsBrandMapper.xml 中 id="selectByExample" 的 SQL  ← 真正执行 SQL
        → 数据库 pms_brand 表
```

### 1.3 依赖与配置

**`pom.xml`** 里的相关依赖：

| 依赖 | 作用 |
|---|---|
| `pagehelper-spring-boot-starter` | MyBatis Starter + 分页插件（二合一） |
| `mybatis-generator-core` | 代码生成器（只在跑 Generator 时用） |
| `druid-spring-boot-4-starter` | 数据库连接池 |
| `mysql-connector-j` | MySQL 驱动 |

**`application.yaml`**：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/mall_tiny?...
    username: root
    password: root123

mybatis:
  mapper-locations:
    - classpath:dao/*.xml
    - classpath*:com/**/mapper/*.xml   # 扫描到 PmsBrandMapper.xml
```

**要搞懂的问题**：
1. `mapper-locations` 是干什么的？（告诉 MyBatis 去哪里找 XML）
2. `classpath` 和 `classpath*` 的区别？（后者能扫描多个 jar/目录）
3. Druid 连接池解决了什么问题？（复用连接，避免频繁创建销毁）

### 1.4 Mapper 接口与 XML 的绑定

看 `PmsBrandMapper.java:8` 和 `PmsBrandMapper.xml:3`：

```java
// 接口
public interface PmsBrandMapper {
    List<PmsBrand> selectByExample(PmsBrandExample example);
    ...
}
```

```xml
<!-- XML -->
<mapper namespace="com.macro.mall.tiny.mbg.mapper.PmsBrandMapper">
  <select id="selectByExample" ...>
```

**绑定规则**：
- XML 的 `namespace` = 接口全限定名
- XML 里标签的 `id` = 接口方法名
- 调用接口方法时，MyBatis 根据这两点找到对应的 SQL

**要搞懂的问题**：
1. 为什么只有接口没有实现类也能注入使用？（动态代理）
2. `#{id}` 和 `${id}` 的区别？（预编译占位符 vs 字符串拼接，SQL 注入风险）

### 1.5 resultMap：表字段 → 对象属性

看 `PmsBrandMapper.xml:4-18`：

```xml
<resultMap id="BaseResultMap" type="com.macro.mall.tiny.mbg.model.PmsBrand">
  <id     column="id"           jdbcType="BIGINT"  property="id" />
  <result column="first_letter" jdbcType="VARCHAR" property="firstLetter" />
  ...
</resultMap>

<!-- 继承 BaseResultMap，额外加 BLOB 字段 -->
<resultMap extends="BaseResultMap" id="ResultMapWithBLOBs" type="...PmsBrand">
  <result column="brand_story" jdbcType="LONGVARCHAR" property="brandStory" />
</resultMap>
```

**要搞懂的问题**：
1. `column` 和 `property` 分别指什么？（数据库列名 / Java 属性名）
2. 为什么数据库是 `first_letter`，Java 是 `firstLetter`？（下划线转驼峰）
3. 为什么分两个 resultMap？（`brandStory` 是大字段，MBG 把 BLOB 字段拆开，避免列表查询时读取大字段影响性能）
4. `<id>` 和 `<result>` 的区别？（主键映射，影响缓存和结果去重）

### 1.6 动态 SQL（重点）

`PmsBrandMapper.xml` 是动态 SQL 的绝佳教材，几乎涵盖了所有标签：

| 标签 | 作用 | 项目中位置 |
|---|---|---|
| `<if test="...">` | 条件判断 | `:86` distinct、`:151` insertSelective |
| `<where>` | 自动去掉开头的 AND/OR | `:20` Example_Where_Clause |
| `<trim>` | 自定义前缀/后缀处理 | `:23` 括号包裹、`:150` 拼 INSERT 列 |
| `<set>` | 自动去掉末尾逗号 | `:223` updateByExampleSelective |
| `<foreach>` | 遍历集合 | `:21` 遍历条件、`:37` IN 查询 |
| `<choose>/<when>/<otherwise>` | 多分支选择 | `:25-41` 判断条件类型 |
| `<sql>` + `<include>` | 抽取可复用 SQL 片段 | `:19`、`:77` Base_Column_List |

**练习建议**：把 `Example_Where_Clause`（`:19-47`）逐行读懂，理解 `Criterion` 的四种状态（`noValue`/`singleValue`/`betweenValue`/`listValue`）如何对应四种 SQL 条件。

### 1.7 Example 查询模式（MBG 特色）

看 `PmsBrandExample.java`：

```java
PmsBrandExample example = new PmsBrandExample();
example.createCriteria().andNameLike("%华为%").AndSortGreaterThan(0);
example.setOrderByClause("sort desc");
brandMapper.selectByExample(example);
```

**结构**：
- `Example` 持有 `List<Criteria>`（多个或条件）
- `Criteria` 持有 `List<Criterion>`（多个与条件）
- `Criterion` = 一个具体的 WHERE 条件（`condition` + `value`）

**要搞懂的问题**：
1. `createCriteria()` 和 `or()` 的区别？（AND 组 vs OR 组）
2. 这套 Example 模式在实际项目里还常用吗？（现在更多用 MyBatis-Plus 的 Wrapper，更简洁）
3. 为什么本项目里 `new PmsBrandExample()` 不设任何条件就是"查全部"？（`oredCriteria` 为空 → XML 里不生成 WHERE）

### 1.8 MyBatis Generator（MBG）

本项目所有 `mbg` 包下的类都是**自动生成**的，不要手动改（会被覆盖）。

**工作流程**：

```
generatorConfig.xml（配置表、包路径、生成规则）
       ↓ 运行 Generator.main()
生成：PmsBrand.java / PmsBrandExample.java / PmsBrandMapper.java / PmsBrandMapper.xml
```

**关键配置**（`generatorConfig.xml`）：

```xml
<javaModelGenerator targetPackage="...mbg.model" targetProject="src/main/java"/>   <!-- 实体 -->
<sqlMapGenerator targetPackage="...mbg.mapper" targetProject="src/main/resources"/> <!-- XML -->
<javaClientGenerator type="XMLMAPPER" .../>  <!-- Mapper 接口 -->
<table tableName="pms_brand">                <!-- 要生成的表 -->
```

**自定义生成器**：`CommentGenerator.java` 继承了 `DefaultCommentGenerator`，重写钩子：
- `addFieldComment()` → 加 Javadoc + `@Schema`（Swagger 字段描述）
- `addModelClassComment()` → 加 `import io.swagger.v3.oas.annotations.media.Schema`

**要搞懂的问题**：
1. 新增一张表要改哪些地方？（`generatorConfig.xml` 加 `<table>` → 跑 Generator → 写 Service/Controller）
2. `UnmergeableXmlMappersPlugin` 是干什么的？（重新生成时覆盖 XML，而不是合并）
3. MBG 生成的 CRUD 方法不够用时怎么办？（在 XML 里手写 SQL + 接口加方法）

### 1.9 PageHelper 分页

看 `PmsBrandServiceImpl.java:44-47`：

```java
public List<PmsBrand> listBrand(int pageNum, int pageSize) {
  PageHelper.startPage(pageNum, pageSize);   // 开启分页
  return brandMapper.selectByExample(new PmsBrandExample());  // 紧跟查询
}
```

**原理**：`startPage()` 把分页信息放进 `ThreadLocal`，MyBatis 拦截器在紧接的查询 SQL 后自动拼上 `LIMIT ?, ?`。

**要搞懂的问题**：
1. 为什么 `startPage()` 必须紧跟查询？（ThreadLocal 会被下一个查询消费掉，隔了别的查询会串页）
2. `PageHelper` 如何拿到总条数？（自动执行 `COUNT(*)`）
3. `CommonPage.restPage(list)` 做了什么？（`PageInfo` 提取 pageNum/pageSize/total/totalPage/list）

### 1.10 主键回填

看 `PmsBrandMapper.xml:132-135`：

```xml
<insert id="insert">
  <selectKey keyProperty="id" order="AFTER" resultType="java.lang.Long">
    SELECT LAST_INSERT_ID()
  </selectKey>
  insert into pms_brand (...) values (...)
</insert>
```

**要搞懂的问题**：插入后如何拿到数据库自增的 id？（`selectKey` 查最后插入 id，回填到参数对象的 `id` 属性）

### 1.11 事务

当前项目 Service 层**没有加** `@Transactional`，因为每个方法只有一条 SQL（单条 SQL 天然原子）。

**要学但本项目没体现的**：
1. `@Transactional` 怎么用、传播行为、隔离级别
2. 什么时候必须用？（一个业务操作跨多条 SQL，要么全成功要么全回滚）
3. 回滚规则（默认只回滚 RuntimeException）

---

## 二、建议学习顺序

1. **动态 SQL 标签**（1.6）— 最直接能读懂项目代码
2. **Mapper 接口与 XML 绑定**（1.4）— 理解调用链
3. **resultMap**（1.5）— 理解对象映射
4. **Example 模式**（1.7）— 理解 Service 里的查询写法
5. **PageHelper**（1.9）— 理解分页接口
6. **MBG**（1.8）— 理解代码生成，学会加表
7. **主键回填 + 事务**（1.10、1.11）— 补充完整性

---

## 三、实践任务（学完自测）

1. 给 `PmsBrandMapper.java` 加一个手写方法 `selectByName(String name)`，在 XML 里写 SQL，用 `Example` 之外的方式查询
2. 用 `Example` 写出："查询 showStatus=1 且 sort 在 0~10 之间，按 sort 倒序" 的条件
3. 在 `application.yaml` 打开 MyBatis SQL 日志，观察每个接口实际执行的 SQL：

```yaml
logging:
  level:
    com.macro.mall.tiny.mbg.mapper: debug
```

4. 用 Debug 跟一遍 `GET /brand/list` 的完整链路（断点建议见对话记录），观察 `PageHelper.startPage` 前后 SQL 的变化
5. 在 `generatorConfig.xml` 里新增一张表，跑一次 `Generator.main()`，验证生成的四个文件

---

## 四、后续待补充

（学习过程中遇到新的知识点，继续往本文件追加。可考虑的方向：MyBatis 缓存、MyBatis-Plus、多表关联查询、事务传播等）
