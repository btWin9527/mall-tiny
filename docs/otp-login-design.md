# 用户名 + 动态码登录技术方案

> 状态：方案 A 演示版已实现并联调通过，当前实现用于流程验证。前端调试页在项目根目录 `Html/otp-login.html`。
>
> 演示效果：数据库用户先用「用户名 + 密码」登录并绑定当前设备，之后可以用「用户名 + App 本地生成的 6 位码」直接登录；按将军令默认方式每 30 秒变化，服务端校验 ±1 个时间窗，单个码最长约 60 秒。
>
> 待优化项与优先级见 `otp-improvement-backlog.md`，操作流程见 `otp-login-flow.md`。

## 0. 决策前置：待确认点与实现路径

> 当前实现为方案 A 演示版；不安全的「按用户名直接返回码」接口已移除。完整操作流程见 `otp-login-flow.md`。以下是正式上线前仍需决策的前提。

### 0.1 必须先确认的点

| 序号 | 确认项 | 结论 / 为什么必须确认 |
| --- | --- | --- |
| 1 | 密钥能否存到客户端 App？ | 可以，但必须**账号 ↔ 设备强绑定**：密钥存 Android Keystore / iOS Keychain，绑定后不可随意导出。当前调试页和现有 App 都还没有这个能力 |
| 2 | 6 位码是登录主凭证还是第二步认证？ | 当前已有用户名 + 密码登录。若作为二次认证，**登录接口必须改成两阶段**：密码校验通过只返回临时凭证，**不返回 JWT**；6 位码校验通过后才签发 token。否则密码登录已经给出 token，二次认证没有意义。**本节其余内容及后续方案均不按二次认证设计** |
| 3 | 服务端是否接受新增每用户密钥 / 设备凭证存储？ | 已新增 `ums_admin.otp_secret` 存每用户随机密钥；生产仍要解决加密存储、轮换和设备列表 |
| 4 | 是否需要解绑 / 重置 / 换设备流程？ | 已提供基础解绑接口；生产仍需设备列表、解绑二次确认和审计 |

> 调试直返接口 `GET /admin/otp/code` 仅用于本地联调，后期正式方案中**不再保留**，因此不列为可选方案。本期也不考虑短信/邮件等带外通道。

**核心结论**：客户端仅凭用户名调接口获取密钥或 6 位码，再本地算码登录，没有安全意义。本期聚焦 A / C：都要求先登录绑定当前设备，并把密钥或设备凭证强绑定到该用户；绑定完成后用用户名 + 本地码 / 设备凭证直接登录。

### 0.2 可选实现方式

本期只保留两种方案：A 软件令牌绑定、C 设备凭证/推送确认。B（短信/邮件下发码）与现有验证码登录无本质区别，D（调试直返）不安全，均不纳入。两种方案都按「一次性绑定 + 绑定后直接登录」设计，不引入二次认证流程。

- **方案 A（当前实现）**：服务端生成每用户随机密钥，绑定时下发给 App 并存入 `ums_admin.otp_secret`；App 本地按密钥算 6 位码，服务端用同一密钥校验。绑定接口需已认证，提供基础解绑。
- **方案 C（备选未实现）**：App 持有设备密钥对或凭证，服务端保存公钥/凭证；登录时用设备签名或推送确认，不依赖共享密钥和 6 位码。

两种方案的前提条件、绑定/登录/解绑流程和操作图统一放在 `otp-login-flow.md`。

### 0.3 当前代码所处位置

当前已落地**方案 A 演示版**：

- 用户表增加 `otp_secret` 字段，MBG 已重新生成实体与 Mapper；
- 绑定接口要求已认证，返回每用户随机密钥、`otpauth://` 绑定串和时间步长；
- 提供绑定状态查询和基础解绑接口；
- 调试页用浏览器 `localStorage` + Web Crypto 模拟 App 安全存储与本地算码；
- 动态码登录为单阶段：用户名 + 码校验通过直接签发 JWT；
- 不安全的 `GET /admin/otp/code` 已移除。

## 1. 目标与范围

| 项 | 结论 |
| --- | --- |
| 密码登录 | 保留 `POST /admin/login`，查 `ums_admin` 表，BCrypt 校验 |
| 绑定接口 | `POST /admin/otp/bind/request`、`POST /admin/otp/bind/confirm`、`GET /admin/otp/status`、`POST /admin/otp/unbind`，均需携带 JWT |
| 新增登录 | `POST /admin/login/otp`：用户名 + App 本地 6 位码，成功签发 JWT |
| 动态码原理 | TOTP（RFC 6238）：每用户随机密钥 + HMAC-SHA1 + 动态截断 + 取模 6 位 |
| 密钥存储 | `ums_admin.otp_secret`（Base32），App 端演示存 `localStorage`，生产应存 Keystore/Keychain |
| 有效期 | `step-seconds=30`、`window=1`，校验 `T-1/T/T+1`，单个码最长约 60 秒；Redis 防重放 key TTL 90 秒 |
| 前端 | `Html/otp-login.html`，Vue 3 CDN + Web Crypto 本地算码 |

## 2. 现状与复用点

| 已有能力 | 落点 | 本次怎么用 |
| --- | --- | --- |
| 用户查询 | `UmsAdminMapper.selectByExample()` | 读取用户、密钥，更新 `otp_secret` 和 `login_time` |
| JWT | `JwtTokenUtil.generateToken(UserDetails)` | 绑定接口复用密码登录签发的 token；动态码登录签发同一种 token |
| 安全白名单 | `secure.ignored.urls` | 放行 `/admin/login`、`/admin/login/otp`、`/admin/otp/config`；绑定接口需要认证 |
| Redis | `RedisService` | 存 `otp:used:<用户名>:<时间窗>` 和 `otp:fail:<用户名>` |
| 加密 | JDK `SecureRandom` / `Mac` + Hutool `Base32` | 生成随机密钥、校验 TOTP、输出 otpauth 绑定串 |

## 3. 动态码原理

参数：`T0 = 0`、`step = 30 秒`、`digits = 6`、`HMAC-SHA1`、`window = 1`。

```
secret   = 每用户随机 20 字节，Base32 编码后存 ums_admin.otp_secret 和 App
T        = floor((当前 Unix 秒 - T0) / step)
counter  = T 的 8 字节大端表示
mac      = HMAC-SHA1(secret, counter)
offset   = mac[19] & 0x0F
bin      = ((mac[offset] & 0x7F) << 24) | (mac[offset+1] << 16)
           | (mac[offset+2] << 8) | mac[offset+3]
code     = String.format("%06d", bin % 1_000_000)
```

`window=1` 会校验 `T-1`、`T`、`T+1` 三个时间窗，可容忍约 30 秒时钟偏差；单个码最长约 60 秒，Redis 防重放 key TTL 为 90 秒。

## 4. 接口设计

### 4.0 动态码配置（无需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `GET /admin/otp/config` |
| 认证 | 无需认证，已加入安全白名单 |
| 成功 | `CommonResult<OtpConfigVo>`：`{periodSeconds}` |

供客户端在页面启动时和获取动态码前同步服务端时间步长。若服务端步长调整（如 60 秒改为 30 秒），客户端据此更新本地周期并重置已用码标记，避免按旧步长算码导致校验失败。

```json
{"code":200,"message":"操作成功","data":{"periodSeconds":30}}
```

### 4.1 申请绑定（需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `POST /admin/otp/bind/request` |
| 认证 | `Authorization: <密码登录返回的 JWT>` |
| 成功 | `CommonResult<BindVo>`：`{secret, otpauthUri, remainSeconds, periodSeconds}` |

```json
{"code":200,"message":"操作成功","data":{"secret":"TA2OJMF2I2HP7XGNJ4RJUC7V2QTMSSB2","otpauthUri":"otpauth://totp/mall-tiny%3Atest?secret=...&issuer=mall-tiny&algorithm=SHA1&digits=6&period=30","remainSeconds":18,"periodSeconds":30}}
```

### 4.2 确认绑定（需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `POST /admin/otp/bind/confirm` |
| 请求体 | `{"code":"502666"}` |
| 成功 | `CommonResult<Void>` |

确认接口校验当前码正确后会**消费该码**，同一时间窗内不能再用于动态码登录；需等待下一组码。

### 4.3 绑定状态（需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `GET /admin/otp/status` |
| 成功 | `CommonResult<BindStatusVo>`：`{bound, remainSeconds}` |

### 4.4 解除绑定（需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `POST /admin/otp/unbind` |
| 成功 | `CommonResult<Void>`；同时清空 `ums_admin.otp_secret` 和 Redis 防重放/失败计数 |
| 失败 | 未绑定时 `CommonResult.validateFailed("未绑定动态码")` |

### 4.5 动态码登录（无需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `POST /admin/login/otp` |
| 请求体 | `{"username":"test","code":"502666"}` |
| 成功 | `CommonResult<String>`，值为 `Bearer <token>` |
| 失败 | 未绑定 / 码错误 / 重放 / 失败超限 → `CommonResult.validateFailed("用户名或动态码错误")` |

原 `GET /admin/otp/code` 已移除。

### 4.6 退出登录（需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `POST /admin/logout` |
| 认证 | `Authorization: <当前 JWT>` |
| 成功 | `CommonResult<Void>`；把当前 token 写入 Redis 黑名单，TTL 为 `jwt.expiration` |
| 效果 | 退出后原 token 再访问受保护接口返回 401 |

## 5. 配置与数据库

```sql
ALTER TABLE ums_admin
  ADD COLUMN otp_secret VARCHAR(64) COMMENT '动态码共享密钥（Base32）';
```

```yaml
otp:
  issuer: mall-tiny
  step-seconds: 30
  window: 1
  fail-limit: 5
  key:
    prefix: "otp:"

jwt:
  blacklist:
    prefix: "jwt:blacklist:" # 退出登录后的 token 黑名单 key 前缀

secure:
  ignored:
    urls:
      - /admin/login
      - /admin/login/otp
      - /admin/otp/config

spring:
  web:
    resources:
      static-locations: classpath:/META-INF/resources/,classpath:/resources/,classpath:/static/,classpath:/public/,file:./Html/
```

`file:./Html/` 让调试页可通过 `http://localhost:8080/otp-login.html` 访问；若用 IDE 预览（如 63342 端口）打开，页面会请求 8080，后端已开启 CORS。

## 6. 代码落点

| 文件 | 动作 | 说明 |
| --- | --- | --- |
| `generatorConfig.xml` | 已修改 | 增加 `ums_admin` 表 |
| `mbg/model/UmsAdmin.java` 等 4 个生成文件 | MBG 重新生成 | 含 `otpSecret` 字段，禁止手改 |
| `service/UmsAdminService.java` / `impl` | 已修改 | 增加 `getOtpSecret` / `updateOtpSecret` / `clearOtpSecret` |
| `service/UmsAdminOtpService.java` / `impl` | 已重写 | 生成绑定密钥、确认绑定、绑定状态、解绑、动态码登录 |
| `controller/UmsAdminOtpController.java` | 已重写 | 配置查询、绑定申请、确认、状态、解绑、动态码登录六个接口 |
| `controller/UmsAdminController.java` | 已修改 | 增加 `POST /admin/logout`，把 token 写入 Redis 黑名单 |
| `component/JwtAuthenticationTokenFilter.java` | 已修改 | 认证前检查 token 黑名单，已退出的 token 不再注入 SecurityContext |
| `config/SecurityConfig.java` | 已修改 | 开启 CORS，支持 IDE 预览页跨端口调用 8080 |
| `Html/otp-login.html` | 已重写 | App 风格交互，Vue 3 + Web Crypto 本地算码，顶部增加退出按钮，调试信息折叠展示 |

生成顺序：改表 → `mvn clean compile` → 跑 `Generator.main()` → 再次编译 → 写业务代码。

## 7. 关键实现

- **生成密钥**：`SecureRandom` 生成 20 字节 → `Base32.encode` 去等号 → 写入 `ums_admin.otp_secret`，同时清理当前时间窗的 Redis 使用标记。
- **绑定串**：Controller 用密钥和 `otp.issuer` 拼 `otpauth://totp/...`，可导入认证器 App，并返回 `periodSeconds` 供前端同步时间步长。
- **确认绑定**：用 App 当前码校验服务端同一密钥，并通过防重放标记消费该码。
- **解绑**：`clearOtpSecret()` 用非选择性更新把 `otp_secret` 写成 NULL，并清理当前时间窗的 Redis 标记。
- **动态码登录**：先查用户是否已绑定密钥 → 当前时间窗比对 → Redis 防重放 → 失败计数 → `adminService.generateToken()` 签发 JWT。
- **退出登录**：Controller 把当前 JWT 写入 `jwt:blacklist:<token>`，TTL 等于 `jwt.expiration`；过滤器先查黑名单，命中则跳过认证。
- **本地算码**：调试页用 Web Crypto 的 HMAC-SHA1，并按绑定响应中的 `periodSeconds` 计算，避免前后端步长不一致。

## 8. 演示版限制与问题点

| 类别 | 当前演示版情况 | 正式上线要解决的问题 |
| --- | --- | --- |
| 客户端存储 | 浏览器 `localStorage` 明文保存密钥，可被复制、导出、XSS 读取 | 必须用 Android Keystore / iOS Keychain，密钥不可导出 |
| 设备唯一性 | 没有设备 ID，同一密钥可复制到多台设备，服务端无法区分 | 增加设备注册、deviceId、密钥与设备绑定关系 |
| 绑定安全 | 任何拿到已登录 JWT 的人都能重新绑定并覆盖密钥 | 重新绑定需校验旧码/密码/短信等二次确认，并记录审计 |
| 确认绑定 | 确认码已消费，用户必须等待下一组码才能登录，交互上需明确提示 | 生产可用一次性绑定凭证，避免用户等待整分钟 |
| 密钥下发 | 绑定接口把密钥明文返回一次 | 生产走一次性二维码/加密通道，且仅绑定时可见 |
| 解绑/吊销 | 已提供 `POST /admin/otp/unbind`，清空数据库密钥和 Redis 状态；但没有设备列表，解绑只校验 JWT | 生产增加设备列表、解绑时校验密码/旧码、审计记录 |
| 失败限制 | 只按用户名计数，5 次失败后 90 秒恢复 | 增加 IP / 设备维度限流、指数退避、风控 |
| 防重放 | `hasKey` + `set` 两步非原子，存在并发竞态 | 用 `SETNX EX` 或 Lua 保证原子 |
| 时钟 | 已按将军令默认设 `step=30, window=1`，可容忍约 30 秒偏差；超过一个时间步仍会失败 | NTP 校准或做每用户/设备时间偏移校准 |
| 调试页 | 已改为 App 风格交互；JWT / 密钥放在折叠的「调试信息」中保留显示，依赖 CDN 与 Web Crypto 安全上下文 | 移除调试页，改正式 App/认证器；Web Crypto 需 HTTPS/localhost |
| 跨域 | 调试阶段 CORS 使用 `allowedOriginPatterns("*")`，便于 IDE 预览跨端口调用 | 生产收紧为指定域名，避免任意站点发起请求 |
| 审计 | 无登录日志，`ums_admin_login_log` 未使用 | 成功/失败、绑定/解绑都写审计表 |
| JWT | 已用 Redis 黑名单实现退出，旧 token 立即返回 401；黑名单依赖 Redis 且会占用空间到 token 自然过期 | 生产可改为用户 token 版本号，避免保存完整 token |
| 基础设施 | 已降级：平时启动只需 MySQL + Redis；`EsProduct` 设 `createIndex=false`，ES 接口在未启动时返回明确提示 | 如需真正商品搜索，启动本地 ES 后再调用 `/esProduct/**` |
| 测试 | 目前手工 curl / 页面验证 | 补 TOTP 向量单测、重放/失败计数集成测试 |

## 9. 验证结果

环境：`test/123456` 是数据库中密码可验证的账号；Redis 已启动，本地 Elasticsearch 不需要启动。

| 场景 | 实际结果 |
| --- | --- |
| `POST /admin/login` `test/123456` | 200，返回 `Bearer <token>` |
| 退出前 `GET /admin/info` | 200 |
| `POST /admin/logout`（带 JWT） | 200，token 写入 Redis 黑名单 |
| 退出后 `GET /admin/info`（复用旧 token） | 401 |
| `GET /admin/otp/status`（带 JWT） | 200，返回 `bound` 和 `remainSeconds` |
| `POST /admin/otp/bind/request`（带 JWT） | 200，返回随机 `secret`、`otpauthUri` 和 `periodSeconds=30` |
| `GET /admin/otp/config` | 200，返回 `periodSeconds=30`，无需 JWT |
| App 本地按 secret 算出 6 位码 | 与服务端计算一致 |
| `POST /admin/otp/bind/confirm` | 200，绑定确认成功 |
| `POST /admin/login/otp` 用户名 + 本地码 | 200，返回 `Bearer <token>` |
| 确认绑定后复用同一个码登录 | 404，确认绑定已消费该码 |
| 使用下一时间窗的码登录 | 200，`window=1` 容忍一个时间步偏差 |
| `POST /admin/otp/unbind`（带 JWT） | 200，`ums_admin.otp_secret` 已清空为 NULL |
| 解绑后 `GET /admin/otp/status` | `bound=false` |
| 解绑后 `POST /admin/login/otp` | 404，未绑定时登录失败 |
| 约 60 秒后旧码登录 | 由 `step=30, window=1` 与 90 秒 TTL 保证失效；本次未做长等待实测 |
| `GET /admin/otp/code` | 接口已移除 |

## 10. 前端调试页

`Html/otp-login.html` 改为 App 风格交互：手机外壳、顶部标题栏、底部标签栏；JWT 和密钥放在折叠的「调试信息」中保留显示。通过 Web Crypto 在本地算码，完整演示：

1. 登录页：用户名 + 密码登录；
2. 安全中心：展示动态码设备绑定状态；未绑定时可「绑定当前设备」，已绑定时可「解除绑定」；
3. 确认绑定：得到密钥和 `otpauth://` 绑定串，输入 App 当前 6 位码确认；该码会被消费，页面提示等待下一组码；
4. 动态码登录：进入页面后点击「获取动态码」，再输入或确认本地 6 位码登录；
5. 登录结果：展示 JWT，并可返回安全中心；
6. 顶部「退出」：调用 `/admin/logout` 把 JWT 加入黑名单，前端只清理 token，保留设备绑定密钥。

页面启动时和每次点击「获取动态码」前都会调用 `GET /admin/otp/config` 同步服务端时间步长；若步长变化，会更新本地周期并重置已用码标记，避免服务端调整 `step-seconds` 后客户端仍按旧步长算码导致登录失败。

页面用 `localStorage` 模拟 App 存储密钥；解绑会清理本地密钥与 Redis 状态，退出登录不会清除设备绑定。确认绑定、动态码登录成功后都会把当前码标记为已消费并清空显示；退出登录会清空当前码、停止倒计时并把剩余秒数重置为 0。退出后再次进入动态码登录页不会自动启动倒计时，需点击「获取动态码」。页面交互流程见 `otp-login-flow.md` 第 7 节。

页面可通过 `http://localhost:8080/otp-login.html` 或 IDE 预览打开；调试页把接口地址固定为 `http://localhost:8080`，后端已开启 CORS。`file://` 直接打开不作为推荐方式。
