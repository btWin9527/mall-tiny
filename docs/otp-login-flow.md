# 动态码登录操作流程图

> 本文只描述操作流程。接口字段、配置、限制点见 `otp-login-design.md`。
>
> 定位：`/admin/login/otp` 是第二种登录方式（免密登录），不是 2FA。
>
> 当前已实现方案 A：账号绑定设备后，App 本地按共享密钥生成 6 位码，服务端用同一密钥校验。绑定/解绑需校验当前密码。

## 1. 生命周期总览

```mermaid
flowchart TD
    Start([用户首次使用]) --> Login[用户名 + 密码登录]
    Login --> Status{设备已绑定?}
    Status -- 否 --> Bind[申请绑定并确认]
    Status -- 是 --> OtpLogin[用户名 + 本地 6 位码登录]
    Bind --> OtpLogin
    OtpLogin --> Logout{退出登录?}
    Logout -- 是 --> LogoutFlow[退出登录]
    LogoutFlow --> Login
    Logout -- 否 --> Unbind{需要解绑?}
    Unbind -- 是 --> UnbindFlow[解除绑定]
    Unbind -- 否 --> OtpLogin
    UnbindFlow --> Bind
```

## 2. 方案 A：绑定流程（密码二次确认 + pending）

> 申请绑定阶段只把新密钥写入 Redis `otp:pending:<user>`，**不写数据库**；确认通过后才写库覆盖旧密钥。因此"申请了但没确认"不会导致旧设备失效。

```mermaid
sequenceDiagram
    participant U as 用户
    participant A as App/调试页
    participant B as 后端
    participant D as ums_admin
    participant R as Redis

    U->>A: 输入用户名密码
    A->>B: POST /admin/login
    B->>D: 查询用户并校验 BCrypt
    B-->>A: JWT

    A->>B: POST /admin/otp/bind/request {password} 带 JWT
    B->>B: 校验当前密码
    B->>B: SecureRandom 生成 20 字节密钥并 Base32 编码
    B->>R: 写入 otp:pending:<user>，TTL 10 分钟
    Note over B,D: 不写数据库，旧密钥继续有效
    B-->>A: secret / otpauthUri / periodSeconds

    A->>A: 安全存储 secret 并本地算出 6 位码
    A->>B: POST /admin/otp/bind/confirm {code} 带 JWT
    B->>R: 读取 pending 密钥
    B->>B: 校验当前时间窗 6 位码
    B->>D: 写入 otp_secret（AES-GCM 密文）
    B->>R: 删除 pending，标记该时间窗码已消费
    B-->>A: 200 成功或 404 失败
    Note over A,B: 成功时当前码已消费，需等待下一组码
```

## 3. 方案 A：日常动态码登录（含防爆破限流）

```mermaid
flowchart TD
    Start([用户输入用户名和 6 位码]) --> IpLock{IP 失败次数超限?}
    IpLock -- 是 --> Fail[返回 404 用户名或动态码错误]
    IpLock -- 否 --> AccLock{账号失败次数超限?}
    AccLock -- 是 --> Fail
    AccLock -- 否 --> CheckUser{用户存在且已绑定?}
    CheckUser -- 否 --> Dummy[做一次等量 HMAC 计算<br/>账号维度按存在与否计数]
    Dummy --> IncrIp[累加 IP 失败计数]
    IncrIp --> Fail
    CheckUser -- 是 --> CheckCode{当前时间窗码匹配?}
    CheckCode -- 否 --> IncrBoth[累加账号 + IP 失败计数]
    IncrBoth --> Fail
    CheckCode -- 是 --> CheckUsed{该时间窗已用过?}
    CheckUsed -- 是 --> Fail
    CheckUsed -- 否 --> Mark[SETNX 写入防重放标记]
    Mark --> Clear[清空账号失败计数]
    Clear --> Token[签发 JWT]
    Token --> Success([返回 Bearer token])
```

## 4. 方案 A：绑定状态查询

```mermaid
sequenceDiagram
    participant A as App/调试页
    participant B as 后端
    participant D as ums_admin

    A->>B: GET /admin/otp/status 带 JWT
    B->>D: 查询 otp_secret 是否为空
    D-->>B: 密文或空
    B->>B: 解密后判断是否已绑定
    B-->>A: bound 和 remainSeconds
```

## 5. 方案 A：解除绑定（需密码）

```mermaid
sequenceDiagram
    participant U as 用户
    participant A as App/调试页
    participant B as 后端
    participant D as ums_admin
    participant R as Redis

    U->>A: 输入当前密码并点击解除绑定
    A->>B: POST /admin/otp/unbind {password} 带 JWT
    B->>B: 校验当前密码
    B->>D: 清空 otp_secret
    B->>R: 清理 used / fail / pending
    B-->>A: 200 成功
    A->>A: 清除本地 secret 和绑定串
```

## 6. 方案 A：退出登录

```mermaid
sequenceDiagram
    participant U as 用户
    participant A as App/调试页
    participant B as 后端
    participant R as Redis

    U->>A: 点击顶部退出按钮
    A->>B: POST /admin/logout 带 JWT
    B->>R: 写入 jwt:blacklist:token, TTL=jwt.expiration
    B-->>A: 200 成功
    A->>A: 清理本地 JWT，保留设备绑定密钥
    Note over A,B: 旧 token 再次访问受保护接口返回 401；退出不清除设备绑定
```

## 7. 前端页面交互流程

```mermaid
flowchart TD
    Start([打开调试页]) --> HasToken{已有 JWT?}
    HasToken -- 否 --> Login[登录页]
    HasToken -- 是 --> Home[安全中心]
    Login --> LoginOk[密码登录]
    LoginOk --> Home
    Home --> Bound{设备已绑定?}
    Bound -- 否 --> Bind[输入操作密码后申请绑定]
    Bound -- 是 --> Choose{用户选择}
    Bind --> Confirm[确认绑定]
    Confirm --> Home
    Choose -- 动态码登录 --> Otp[动态码登录页]
    Choose -- 解除绑定 --> Unbind[输入操作密码后解绑]
    Unbind --> Home
    Otp --> Fetch[获取动态码]
    Fetch --> OtpOk[6 位码登录]
    OtpOk --> Result[登录结果]
    Result --> Home
    Home --> LogoutBtn[顶部退出按钮]
    LogoutBtn --> Logout[退出登录]
    Logout --> Reset[清空码并重置倒计时]
    Reset --> Login
```

## 8. 方案 C：设备凭证 / 推送确认流程（备选，未实现）

### 8.1 绑定

```mermaid
flowchart TD
    A1[用户名 + 密码登录 App] --> A2[App 生成设备密钥对]
    A2 --> A3[POST /admin/device/bind 带 JWT 上传公钥]
    A3 --> A4[服务端记录 deviceId 和公钥]
    A4 --> A5[App 私钥存入 Keystore 或 Keychain]
```

### 8.2 日常登录

```mermaid
flowchart TD
    B1[用户输入用户名] --> B2[App 用设备私钥签名]
    B2 --> B3[POST /admin/login/device]
    B3 --> B4{服务端验签或推送确认}
    B4 -- 通过 --> B5[签发 JWT]
    B4 -- 失败 --> B6[返回登录失败]
```

方案 C 不要求用户输入 6 位码，设备凭证本身就是登录凭据；相比 A，不需要把共享密钥下发到客户端，但需要设备注册、推送和吊销机制。
