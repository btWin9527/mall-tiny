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

  private final UmsAdminService adminService;
  private final RedisService redisService;

  @Value("${otp.step-seconds}")
  private long stepSeconds;

  @Value("${otp.window}")
  private int window;

  @Value("${otp.fail-limit}")
  private int failLimit;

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
    adminService.updateOtpSecret(username, secret);
    // 重新绑定时清掉当前时间窗的使用标记，避免旧标记影响新码登录
    clearRedisState(username);
    return secret;
  }

  @Override
  public boolean confirmBind(String username, String code) {
    String secret = getBoundSecret(username, code);
    if (secret == null) {
      return false;
    }
    long step = matchStep(secret, code);
    // 确认绑定已经消费了当前时间窗的码，不能再用于登录
    return step >= 0 && markUsed(username, step);
  }

  @Override
  public String login(String username, String code) {
    if (adminService.getAdminByUsername(username) == null) {
      return null;
    }
    String failKey = keyPrefix + "fail:" + username;
    Object failValue = redisService.get(failKey);
    int fails = failValue == null ? 0 : ((Number) failValue).intValue();
    if (fails >= failLimit) {
      return null;
    }

    String secret = adminService.getOtpSecret(username);
    if (StrUtil.isBlank(secret)) {
      return null;
    }
    long step = matchStep(secret, code);
    if (step < 0 || !markUsed(username, step)) {
      if (fails == 0) {
        redisService.set(failKey, 1, ttlSeconds());
      } else {
        redisService.incr(failKey, 1);
      }
      return null;
    }
    redisService.del(failKey);
    return adminService.generateToken(username);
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
    clearRedisState(username);
    return true;
  }

  @Override
  public long getRemainSeconds() {
    return stepSeconds - (Instant.now().getEpochSecond() % stepSeconds);
  }

  /** 清理防重放和失败计数，绑定/解绑都调用 */
  private void clearRedisState(String username) {
    for (long step = currentStep() - window; step <= currentStep() + window; step++) {
      redisService.del(keyPrefix + "used:" + username + ":" + step);
    }
    redisService.del(keyPrefix + "fail:" + username);
  }

  /** 确认绑定前先检查格式与用户状态 */
  private String getBoundSecret(String username, String code) {
    if (StrUtil.isBlank(username) || StrUtil.isBlank(code) || code.length() != 6 || !StrUtil.isNumeric(code)) {
      return null;
    }
    if (adminService.getAdminByUsername(username) == null) {
      return null;
    }
    String secret = adminService.getOtpSecret(username);
    return StrUtil.isBlank(secret) ? null : secret;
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

  /** 同一时间窗的码只允许使用一次，hasKey + set 为演示实现 */
  private boolean markUsed(String username, long step) {
    String usedKey = keyPrefix + "used:" + username + ":" + step;
    if (Boolean.TRUE.equals(redisService.hasKey(usedKey))) {
      return false;
    }
    redisService.set(usedKey, 1, ttlSeconds());
    return true;
  }

  private long ttlSeconds() {
    return stepSeconds * (2L * window + 1);
  }

  private long currentStep() {
    return Instant.now().getEpochSecond() / stepSeconds;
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
