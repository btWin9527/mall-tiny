package com.macro.mall.tiny.service;

import com.macro.mall.tiny.common.api.CommonResult;

/**
 * @author Administrator
 * @description
 * @date 2026/11/30
 */
public interface UmsMemberService {
  /**
   * generate auth code
   */
  CommonResult generateAuthCode(String telephone);

  /**
   * verify whether the auth code matches the mobile number
   */
  CommonResult verifyAuthCode(String telephone, String authCode);
}
