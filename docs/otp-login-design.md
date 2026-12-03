# 用户名 + 动态码登录技术方案

> 状态：方案 A 已按「第二种登录方式（免密登录）」定位完成安全加固（阶段一 + 阶段二）。前端调试页在项目根目录 `Html/otp-login.html`。
>
> **定位**：`/admin/login/otp` 是独立第二登录入口，与密码登录并列、都签发完整 JWT，**不是 2FA**。因此安全基线要求「免密登录强度不低于密码登录」：绑定/解绑必须校验当前密码，密钥加密存储，并做账号 + IP 双维度限流。
>
> **动态码**：RFC 6238 TOTP，每 30 秒更新，服务端校验 ±1 个时间窗，单个码最长约 60 秒。30 秒是标准默认值（生态兼容 + 短有效期），**不是**用来抗时钟误差；抗误差靠窗口或偏移校准（见 `otp-improvement-backlog.md`）。
>
> 待办项与优先级见 `otp-improvement-backlog.md`，操作流程见 `otp-login-flow.md`。

## 1. 目标与范围

| 项 | 结论 |
| --- | --- |
| 密码登录 | 保留 `POST /admin/login`，查 `ums_admin`，BCrypt 校验 |
| 绑定接口 | `POST /admin/otp/bind/request`（需密码）、`POST /admin/otp/bind/confirm`、`GET /admin/otp/status`、`POST /admin/otp/unbind`（需密码），均需携带 JWT |
| 新增登录 | `POST /admin/login/otp`：用户名 + App 本地 6 位码，成功签发 JWT |
| 动态码原理 | TOTP（RFC 6238）：每用户随机密钥 + HMAC-SHA1 + 动态截断 + 取模 6 位 |
| 密钥存储 | `ums_admin.otp_secret` 存 AES-GCM 密文（`enc:` 前缀），主密钥来自 `OTP_ENC_KEY`，不落数据库 |
| 绑定模型 | 单设备：一台设备绑定后新绑定覆盖旧密钥；多设备见 backlog P1 |
| 有效期 | `step-seconds=30`、`window=1`，校验 `T-1/T/T+1`；防重放 key TTL 90 秒 |
| 防爆破 | 账号 5 次 / IP 20 次 / 300 秒；不存在用户也计入 IP 维度 |
| 审计 | `ums_admin_audit_log` 记录密码登录、动态码登录、绑定申请、确认、解绑 |

## 2. 安全模型

免密登录用「持有已绑定设备」替代密码，所以安全重心在密钥的生命周期，而不是码怎么算：

| 能力 | 实现 |
| --- | --- |
| 密钥保密 | 数据库存 AES-GCM 密文，主密钥在配置/环境变量，库泄露不等于拿到密钥 |
| 可吊销 | 解绑清空密钥与所有 Redis 状态 |
| 授予强认证 | 申请绑定、解绑都校验当前密码，JWT 被盗不能直接换绑 |
| 防重放 | 同一时间窗的码只允许使用一次，`SETNX` 原子写入 |
| 防爆破 | 账号 + IP 双维度固定窗口计数，超限拒绝 |
| 防枚举 | 统一错误信息；不存在/未绑定用户也执行一次等量 HMAC 计算 |
| 可追溯 | 关键事件写审计表 |

## 3. 动态码原理

参数：`T0 = 0`、`step = 30 秒`、`digits = 6`、`HMAC-SHA1`、`window = 1`。

```
secret   = 每用户随机 20 字节，Base32 编码；库里存 AES-GCM 密文
T        = floor((当前 Unix 秒 - T0) / step)
counter  = T 的 8 字节大端表示
mac      = HMAC-SHA1(secret, counter)
offset   = mac[19] & 0x0F
bin      = ((mac[offset] & 0x7F) << 24) | (mac[offset+1] << 16)
           | (mac[offset+2] << 8) | mac[offset+3]
code     = String.format("%06d", bin % 1_000_000)
```

`window=1` 校验 `T-1`、`T`、`T+1`，可容忍约一个时间步的时钟偏差；单个码最长约 60 秒，Redis 防重放 key TTL 为 90 秒。

> 说明：30 秒步长下，同一偏差比 60 秒步长更容易失败；若需更强容错，应做客户端/服务端偏移校准，而不是缩小步长。

## 4. 接口设计

时间步长固定 30 秒，客户端与服务端各自按标准实现，不通过接口下发周期参数。

### 4.1 申请绑定（需 JWT + 当前密码）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `POST /admin/otp/bind/request` |
| 请求体 | `{"password":"123456"}` |
| 认证 | `Authorization: <密码登录返回的 JWT>` |
| 成功 | `CommonResult<BindVo>`：`{secret, otpauthUri, remainSeconds, periodSeconds}` |
| 失败 | 密码错误 `CommonResult.validateFailed("密码错误")` |

```json
{"code":200,"message":"操作成功","data":{"secret":"TA2OJMF2I2HP7XGNJ4RJUC7V2QTMSSB2","otpauthUri":"otpauth://totp/mall-tiny%3Atest?secret=...&issuer=mall-tiny&algorithm=SHA1&digits=6&period=30","remainSeconds":18,"periodSeconds":30}}
```

> 该阶段只把密钥写入 Redis `otp:pending:<user>`，不写数据库；确认前旧密钥继续有效。

### 4.2 确认绑定（需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `POST /admin/otp/bind/confirm` |
| 请求体 | `{"code":"502666"}` |
| 成功 | `CommonResult<Void>` |
| 失败 | 无 pending 或码错误 → `CommonResult.validateFailed("动态码错误或绑定申请已过期")` |

确认通过后把 pending 密钥加密写入 `ums_admin.otp_secret`，并消费当前时间窗的码；同一码不能再用于登录。

### 4.3 绑定状态（需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `GET /admin/otp/status` |
| 成功 | `CommonResult<BindStatusVo>`：`{bound, remainSeconds}` |

### 4.4 解除绑定（需 JWT + 当前密码）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `POST /admin/otp/unbind` |
| 请求体 | `{"password":"123456"}` |
| 成功 | `CommonResult<Void>`；清空 `otp_secret` 和 Redis 的 used / fail / pending |
| 失败 | 密码错误或未绑定 |

### 4.5 动态码登录（无需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `POST /admin/login/otp` |
| 请求体 | `{"username":"test","code":"502666"}` |
| 成功 | `CommonResult<String>`，值为 `Bearer <token>` |
| 失败 | 未绑定 / 码错误 / 重放 / 超限 → `CommonResult.validateFailed("用户名或动态码错误")` |

### 4.6 退出登录（需 JWT）

| 项 | 内容 |
| --- | --- |
| 方法 / 路径 | `POST /admin/logout` |
| 成功 | `CommonResult<Void>`；把当前 token 写入 Redis 黑名单，TTL 为 `jwt.expiration` |
| 效果 | 退出后原 token 再访问受保护接口返回 401；**不清除设备绑定** |

## 5. 配置与数据库

### 5.1 数据库变更

```sql
-- 密钥改存密文，列放宽到 255（enc: + Base64 约 84 字符）
ALTER TABLE ums_admin
  MODIFY COLUMN otp_secret VARCHAR(255) COMMENT '动态码密钥（AES-GCM 密文，enc: 前缀）';

-- 审计日志表
CREATE TABLE IF NOT EXISTS ums_admin_audit_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  admin_username VARCHAR(64) NOT NULL,
  event VARCHAR(32) NOT NULL COMMENT 'LOGIN_PASSWORD / LOGIN_OTP / BIND_REQUEST / BIND_CONFIRM / UNBIND',
  success TINYINT NOT NULL COMMENT '1 成功 0 失败',
  ip VARCHAR(64) DEFAULT NULL,
  detail VARCHAR(255) DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_username_time (admin_username, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台用户审计日志';
```

> 已有明文 `otp_secret` 无需手动迁移：读取时按“无 `enc:` 前缀即明文”兼容，下次重新绑定时自动转为密文。

### 5.2 配置

```yaml
otp:
  issuer: mall-tiny
  step-seconds: 30          # RFC 6238 标准默认
  window: 1                 # 校验 T-1/T/T+1
  fail-limit: 5             # 账号失败次数
  fail-window-seconds: 300  # 失败窗口，也是超限锁定时间
  ip-fail-limit: 20         # IP 失败次数
  pending-ttl-seconds: 600  # 绑定 pending 有效期
  enc:
    key: ${OTP_ENC_KEY:mall-tiny-dev-otp-key-change-in-prod}  # 生产用环境变量覆盖
  key:
    prefix: "otp:"

jwt:
  blacklist:
    prefix: "jwt:blacklist:"

secure:
  ignored:
    urls:
      - /admin/login
      - /admin/login/otp
```

### 5.3 Redis key

| key | 用途 | TTL |
| --- | --- | --- |
| `otp:pending:<user>` | 待确认密钥 | 600 秒 |
| `otp:used:<user>:<step>` | 防重放标记 | `30 × 3 = 90` 秒 |
| `otp:fail:<user>` | 账号失败计数 | 300 秒 |
| `otp:fail:ip:<ip>` | IP 失败计数 | 300 秒 |

## 6. 代码落点

| 文件 | 说明 |
| --- | --- |
| `mbg/model/UmsAdmin.java` 等 | MBG 生成，含 `otpSecret` 字段，禁止手改 |
| `service/UmsAdminService.java` / `impl` | 新增 `checkPassword`；`getOtpSecret` 解密、`updateOtpSecret` 加密 |
| `service/UmsAdminOtpService.java` / `impl` | 绑定 pending、确认、状态、解绑、动态码登录、双维度限流 |
| `controller/UmsAdminOtpController.java` | 绑定/解绑校验密码、登录传 IP、审计埋点 |
| `controller/UmsAdminController.java` | 密码登录审计埋点 |
| `common/utils/OtpSecretCipher.java` | AES-GCM 加解密，密文带 `enc:` 前缀 |
| `service/UmsAdminAuditService.java` / `impl` | 审计落库，失败只告警 |
| `service/RedisService.java` / `impl` | 新增 `setIfAbsent`（SETNX） |
| `Html/otp-login.html` | 调试页，绑定/解绑需输入操作密码 |

## 7. 关键实现

- **绑定 pending**：`bindOtp` 只写 Redis pending，确认前不覆盖旧密钥；`confirmBind` 校验通过后才写库并删除 pending。
- **密码二次确认**：`bind/request`、`unbind` 在 Controller 用 `adminService.checkPassword` 校验当前密码。
- **密钥加密**：`OtpSecretCipher` 用 AES-GCM，12 字节随机 IV，密文格式 `enc:Base64(IV+密文+tag)`；主密钥经 SHA-256 派生，来自 `otp.enc.key`。
- **原子防重放**：`markUsed` 用 `setIfAbsent`（SETNX + EX），并发同一码只有一个成功。
- **重放不计失败**：码正确但已用直接拒绝，不累加失败计数，避免网络重试误锁用户。
- **双维度限流**：`recordFailure` 总是累加 IP 计数，账号存在时再累加账号计数；成功登录只清账号计数，保留 IP 计数。
- **防枚举**：用户不存在/未绑定时，对假密钥执行一次等量 `matchStep` 计算，降低时序差异。
- **审计**：关键事件写 `ums_admin_audit_log`，写库失败只 warn，不阻断主流程。
- **解密失败 fail-closed**：`otp_secret` 解不开视为未绑定，需重新绑定，不会放行。

## 8. 限制与待办

| 类别 | 当前情况 | 正式上线要解决 |
| --- | --- | --- |
| 客户端存储 | 调试页用 `localStorage` 明文保存密钥 | 必须用 Android Keystore / iOS Keychain，密钥不可导出 |
| 密钥下发 | 绑定接口一次性明文返回密钥 | 生产走一次性二维码/加密通道 |
| 设备唯一性 | 单设备模型，无 deviceId | 见 backlog P1，多设备独立密钥与单独吊销 |
| 时钟容错 | 固定 `window=1`，无偏移校准 | 见 backlog P1，记录并补偿 client-server 偏移 |
| 等待成本 | 确认绑定会消费当前码，最长等 60 秒 | 独立一次性绑定确认凭证 |
| 密钥轮换 | 换主密钥后旧密文解不开 | 新老主密钥双读、按需重加密 |
| JWT | 黑名单存完整 token | 改 jti 或用户 token 版本号 |
| 测试 | 手工 curl / 页面验证 | TOTP RFC 向量单测、重放/限流/解密集成测试 |

## 9. 验证

环境：`test/123456` 是数据库中密码可验证的账号；MySQL 8.4 + Redis。

> 以下场景已于 2026-12-03 本机实测通过：编译、Spring 上下文启动、完整接口流程、防重放、限流、审计落库、密文存储。

| 场景 | 预期结果 |
| --- | --- |
| `POST /admin/login` `test/123456` | 200，返回 `Bearer <token>` |
| 无密码调用 `POST /admin/otp/bind/request` | 404/失败，提示密码错误 |
| 带密码调用 `POST /admin/otp/bind/request` | 200，返回 secret / otpauthUri |
| 申请后（不确认）用旧密钥登录 | 仍可用，旧密钥未被覆盖 |
| `POST /admin/otp/bind/confirm` | 200，`otp_secret` 变为 `enc:` 密文 |
| 确认后复用同一个码登录 | 失败，该时间窗码已消费 |
| 使用下一时间窗的码登录 | 200 |
| 同一正确码连续重试 5 次 | 不被锁（重放不计失败） |
| 连续输错 5 次 | 账号锁定，到窗口过期前拒绝 |
| 无密码调用 `POST /admin/otp/unbind` | 失败，提示密码错误 |
| 带密码解绑 | 200，`otp_secret` 清空，used/fail/pending 清理 |
| 查询 `ums_admin_audit_log` | 能看到登录/绑定/确认/解绑记录 |

> 编译已通过（`mvn clean compile`）。运行时的接口联调需在本地 MySQL + Redis 环境执行。

## 10. 前端调试页

`Html/otp-login.html` 为 App 风格交互：手机外壳、顶部标题栏、底部标签栏，JWT 和密钥放在折叠的「调试信息」中。

1. 登录页：用户名 + 密码登录；
2. 安全中心：展示绑定状态；需输入「操作密码」后绑定/解绑；
3. 确认绑定：得到密钥和 `otpauth://` 绑定串，输入 App 当前 6 位码确认；
4. 动态码登录：点击「获取动态码」后输入 6 位码登录；
5. 登录结果：展示 JWT；
6. 顶部「退出」：调用 `/admin/logout` 把 JWT 加入黑名单，保留设备绑定密钥。

时间步长固定 30 秒，客户端按 RFC 6238 本地算码，不通过接口下发周期。页面用 `localStorage` 模拟 App 存储密钥；解绑清理本地密钥与 Redis 状态，退出登录不清设备绑定。
