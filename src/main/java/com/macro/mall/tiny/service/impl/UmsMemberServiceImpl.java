package com.macro.mall.tiny.service.impl;

import com.macro.mall.tiny.common.api.CommonResult;
import com.macro.mall.tiny.service.RedisService;
import com.macro.mall.tiny.service.UmsMemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Random;

/**
 * @author Administrator
 * @description
 * @date 2026/11/30
 */
@Service
@RequiredArgsConstructor
public class UmsMemberServiceImpl implements UmsMemberService {

  private final RedisService redisService;

  @Value("${redis.key.prefix.authCode}")
  private String REDIS_KEY_PREFIX_AUTH_CODE;
  @Value("${redis.key.expire.authCode}")
  private Long AUTH_CODE_EXPIRE_SECONDS;

  @Override
  public CommonResult generateAuthCode(String telephone) {
    StringBuilder sb = new StringBuilder();
    Random random = new Random();
    for (int i = 0; i < 6; i++) {
      sb.append(random.nextInt(10));
    }

    // 验证码绑定手机号并存储到redis
    redisService.set(REDIS_KEY_PREFIX_AUTH_CODE + telephone, sb.toString());
    redisService.expire(REDIS_KEY_PREFIX_AUTH_CODE + telephone, AUTH_CODE_EXPIRE_SECONDS);

    return CommonResult.success(sb.toString(), "获取验证码成功");
  }

  @Override
  public CommonResult verifyAuthCode(String telephone, String authCode) {
    if (authCode.isEmpty()) {
      return CommonResult.failed("请输入验证码");
    }
    String realAuthCode = redisService.get(REDIS_KEY_PREFIX_AUTH_CODE + telephone).toString();
    boolean result = authCode.equals(realAuthCode);
    if (result) {
      return CommonResult.success(null, "验证码校验成功");
    } else {
      return CommonResult.failed("验证码不正确");
    }
  }

}
