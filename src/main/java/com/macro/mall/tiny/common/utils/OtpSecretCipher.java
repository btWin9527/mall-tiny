package com.macro.mall.tiny.common.utils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 动态码密钥加解密：AES-GCM，密文格式 enc:Base64(IV + 密文 + tag)。
 * 主密钥来自配置 otp.enc.key（生产用环境变量 OTP_ENC_KEY 覆盖），不落数据库。
 */
@Component
public class OtpSecretCipher {
  private static final String PREFIX = "enc:";
  private static final String TRANSFORMATION = "AES/GCM/NoPadding";
  private static final int IV_BYTES = 12;
  private static final int TAG_BITS = 128;

  private final SecureRandom random = new SecureRandom();
  private final SecretKeySpec keySpec;

  public OtpSecretCipher(@Value("${otp.enc.key}") String masterKey) {
    this.keySpec = new SecretKeySpec(sha256(masterKey), "AES");
  }

  /** 加密明文密钥，返回带 enc: 前缀的密文 */
  public String encrypt(String plain) {
    if (plain == null) {
      return null;
    }
    try {
      byte[] iv = new byte[IV_BYTES];
      random.nextBytes(iv);
      Cipher cipher = Cipher.getInstance(TRANSFORMATION);
      cipher.init(Cipher.ENCRYPT_MODE, keySpec, new GCMParameterSpec(TAG_BITS, iv));
      byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
      byte[] output = new byte[iv.length + encrypted.length];
      System.arraycopy(iv, 0, output, 0, iv.length);
      System.arraycopy(encrypted, 0, output, iv.length, encrypted.length);
      return PREFIX + Base64.getEncoder().encodeToString(output);
    } catch (Exception e) {
      throw new IllegalStateException("动态码密钥加密失败", e);
    }
  }

  /** 解密；非 enc: 前缀视为历史明文原样返回；密文损坏返回 null */
  public String decrypt(String stored) {
    if (stored == null) {
      return null;
    }
    if (!stored.startsWith(PREFIX)) {
      return stored;
    }
    try {
      byte[] data = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
      byte[] iv = new byte[IV_BYTES];
      System.arraycopy(data, 0, iv, 0, IV_BYTES);
      Cipher cipher = Cipher.getInstance(TRANSFORMATION);
      cipher.init(Cipher.DECRYPT_MODE, keySpec, new GCMParameterSpec(TAG_BITS, iv));
      byte[] plain = cipher.doFinal(data, IV_BYTES, data.length - IV_BYTES);
      return new String(plain, StandardCharsets.UTF_8);
    } catch (Exception e) {
      return null;
    }
  }

  private static byte[] sha256(String text) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
    } catch (Exception e) {
      throw new IllegalStateException("主密钥派生失败", e);
    }
  }
}
