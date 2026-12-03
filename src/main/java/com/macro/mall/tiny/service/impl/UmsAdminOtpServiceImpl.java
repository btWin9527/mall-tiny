package com.macro.mall.tiny.service.impl;

import cn.hutool.core.codec.Base32;
import cn.hutool.core.util.StrUtil;
import com.macro.mall.tiny.service.RedisService;
import com.macro.mall.tiny.service.UmsAdminOtpService;
import com.macro.mall.tiny.service.UmsAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;

/**
 * 动态码服务实现：每用户随机密钥存 ums_admin，App 持有同一密钥本地算码。
 */
@Service
@RequiredArgsConstructor
public class UmsAdminOtpServiceImpl implements UmsAdminOtpService {
  private static final String HMAC_SHA1 = "HmacSHA1";
  private static final int SECRET_BYTES = 20;
  private static final int MOD = 1_000_000;
  private static final int CODE_LENGTH = 6;
  /** 用户不存在/未绑定时用于等量计算的假密钥，降低账号枚举的时序差异 */
  private static final String DUMMY_SECRET = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";

  private final UmsAdminService adminService;
  private final RedisService redisService;

  @Value("${otp.step-seconds}")
  private long stepSeconds;

  @Value("${otp.window}")
  private int window;

  @Value("${otp.fail-limit}")
  private int failLimit;

  @Value("${otp.fail-window-seconds:300}")
  private long failWindowSeconds;

  @Value("${otp.ip-fail-limit:20}")
  private int ipFailLimit;

  @Value("${otp.pending-ttl-seconds:600}")
  private long pendingTtlSeconds;

  @Value("${otp.key.prefix}")
  private String keyPrefix;

  @Override
  public String bindOtp(String username) {
    if (StrUtil.isBlank(username) || adminService.getAdminByUsername(username) == null) {
      return null;
    }
    byte[] bytes = new byte[SECRET_BYTES];
    new SecureRandom().nextBytes(bytes);
    String secret = Base32.encode(bytes).replace("=", "");
    // 仅暂存待确认密钥，确认前不覆盖已生效的旧密钥
    redisService.set(pendingKey(username), secret, pendingTtlSeconds);
    return secret;
  }

  @Override
  public boolean confirmBind(String username, String code) {
    if (StrUtil.isBlank(username) || adminService.getAdminByUsername(username) == null) {
      return false;
    }
    if (!isValidCode(code)) {
      return false;
    }
    Object pending = redisService.get(pendingKey(username));
    if (pending == null) {
      return false;
    }
    String secret = pending.toString();
    long step = matchStep(secret, code);
    if (step < 0) {
      return false;
    }
    // 确认通过后才写入数据库；单设备模型，新密钥覆盖旧密钥
    adminService.updateOtpSecret(username, secret);
    redisService.del(pendingKey(username));
    // 确认用的码不能再用于登录
    markUsed(username, step);
    return true;
  }

  @Override
  public String login(String username, String code, String ip) {
    if (StrUtil.isBlank(username) || !isValidCode(code)) {
      return null;
    }
    // IP 维度限流先于用户判断，防止对不存在的用户名无限探测
    if (isLocked(ipFailKey(ip), ipFailLimit)) {
      return null;
    }
    if (isLocked(failKey(username), failLimit)) {
      return null;
    }
    boolean exists = adminService.getAdminByUsername(username) != null;
    String secret = exists ? adminService.getOtpSecret(username) : null;
    if (StrUtil.isBlank(secret)) {
      // 常量时间：不存在/未绑定也做一次等价计算，降低账号枚举的时序差异
      matchStep(DUMMY_SECRET, code);
      recordFailure(username, ip, exists);
      return null;
    }
    long step = matchStep(secret, code);
    if (step >= 0) {
      if (markUsed(username, step)) {
        // 登录成功清账号失败计数；IP 计数保留，防批量撞库
        clearFailState(username);
        return adminService.generateToken(username);
      }
      // 码正确但已被使用：不计失败，直接拒绝
      return null;
    }
    // 用户不存在 / 未绑定 / 码错误：统一计失败
    recordFailure(username, ip, exists);
    return null;
  }

  @Override
  public boolean isBound(String username) {
    if (StrUtil.isBlank(username) || adminService.getAdminByUsername(username) == null) {
      return false;
    }
    return StrUtil.isNotBlank(adminService.getOtpSecret(username));
  }

  @Override
  public boolean unbindOtp(String username) {
    if (StrUtil.isBlank(username) || adminService.getAdminByUsername(username) == null) {
      return false;
    }
    if (StrUtil.isBlank(adminService.getOtpSecret(username))) {
      return false;
    }
    adminService.clearOtpSecret(username);
    clearUsedState(username);
    clearFailState(username);
    redisService.del(pendingKey(username));
    return true;
  }

  @Override
  public long getRemainSeconds() {
    return stepSeconds - (Instant.now().getEpochSecond() % stepSeconds);
  }

  /** 清理当前时间窗及相邻窗口的防重放标记 */
  private void clearUsedState(String username) {
    long current = currentStep();
    for (long step = current - window; step <= current + window; step++) {
      redisService.del(usedKey(username, step));
    }
  }

  private void clearFailState(String username) {
    redisService.del(failKey(username));
  }

  /** 同一时间窗的码只允许使用一次，用 SETNX 保证原子 */
  private boolean markUsed(String username, long step) {
    return Boolean.TRUE.equals(redisService.setIfAbsent(usedKey(username, step), 1, usedTtlSeconds()));
  }

  /** 记录一次失败：IP 维度始终计数，账号维度仅在用户存在时计数 */
  private void recordFailure(String username, String ip, boolean userExists) {
    incrWithTtl(ipFailKey(ip), failWindowSeconds);
    if (userExists) {
      incrWithTtl(failKey(username), failWindowSeconds);
    }
  }

  /** 计数自增，首次计数时设置过期时间，形成固定窗口 */
  private void incrWithTtl(String key, long ttl) {
    Long count = redisService.incr(key, 1);
    if (count != null && count == 1L) {
      redisService.expire(key, ttl);
    }
  }

  private boolean isLocked(String key, int limit) {
    Object value = redisService.get(key);
    if (value == null) {
      return false;
    }
    try {
      return Long.parseLong(value.toString()) >= limit;
    } catch (NumberFormatException e) {
      return false;
    }
  }

  private long usedTtlSeconds() {
    return stepSeconds * (2L * window + 1);
  }

  private boolean isValidCode(String code) {
    return StrUtil.isNotBlank(code) && code.length() == CODE_LENGTH && StrUtil.isNumeric(code);
  }

  private long currentStep() {
    return Instant.now().getEpochSecond() / stepSeconds;
  }

  private String pendingKey(String username) {
    return keyPrefix + "pending:" + username;
  }

  private String usedKey(String username, long step) {
    return keyPrefix + "used:" + username + ":" + step;
  }

  private String failKey(String username) {
    return keyPrefix + "fail:" + username;
  }

  private String ipFailKey(String ip) {
    return keyPrefix + "fail:ip:" + (StrUtil.isBlank(ip) ? "unknown" : ip);
  }

  /** 找到匹配的时间窗编号，未匹配返回 -1 */
  private long matchStep(String secret, String code) {
    byte[] key = decodeSecret(secret);
    long current = currentStep();
    for (long step = current - window; step <= current + window; step++) {
      String expected = generateCode(key, step);
      if (MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
              code.getBytes(StandardCharsets.UTF_8))) {
        return step;
      }
    }
    return -1;
  }

  private byte[] decodeSecret(String secret) {
    StringBuilder padded = new StringBuilder(secret.trim().toUpperCase());
    while (padded.length() % 8 != 0) {
      padded.append('=');
    }
    return Base32.decode(padded.toString());
  }

  private String generateCode(byte[] key, long step) {
    byte[] counter = ByteBuffer.allocate(Long.BYTES).putLong(step).array();
    byte[] mac = hmac(key, counter);
    int offset = mac[mac.length - 1] & 0x0F;
    int bin = ((mac[offset] & 0x7F) << 24)
            | ((mac[offset + 1] & 0xFF) << 16)
            | ((mac[offset + 2] & 0xFF) << 8)
            | (mac[offset + 3] & 0xFF);
    return String.format("%06d", bin % MOD);
  }

  private byte[] hmac(byte[] key, byte[] data) {
    try {
      Mac mac = Mac.getInstance(HMAC_SHA1);
      mac.init(new SecretKeySpec(key, HMAC_SHA1));
      return mac.doFinal(data);
    } catch (Exception e) {
      throw new IllegalStateException("HMAC 计算失败", e);
    }
  }
}
