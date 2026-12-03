package com.macro.mall.tiny.service;

import com.macro.mall.tiny.domain.AdminUserDetails;
import com.macro.mall.tiny.domain.UmsResource;

import java.util.List;

/** 后台用户服务：加载用户、资源列表并签发 JWT。 */
public interface UmsAdminService {
  /**
   * 根据用户名获取信息
   */
  AdminUserDetails getAdminByUsername(String username);

  /**
   * 获取资源列表
   */
  List<UmsResource> getResourceList();

  /**
   * 登录
   */
  String login(String username, String password);

  /**
   * 校验当前用户的明文密码，用于绑定/解绑动态码前的二次确认
   */
  boolean checkPassword(String username, String rawPassword);

  /**
   * 签发 JWT：密码登录与动态码登录共用
   */
  String generateToken(String username);

  /**
   * 获取用户动态码密钥，未绑定返回 null
   */
  String getOtpSecret(String username);

  /**
   * 保存用户动态码密钥
   */
  void updateOtpSecret(String username, String secret);

  /**
   * 清空用户动态码密钥（解除绑定）
   */
  void clearOtpSecret(String username);
}
