package com.macro.mall.tiny.service;

/**
 * 后台用户动态码服务：方案 A，登录后绑定设备，App 本地按密钥算码。
 */
public interface UmsAdminOtpService {
  /**
   * 为当前用户生成并保存随机密钥，返回 Base32 种子；用户不存在返回 null
   */
  String bindOtp(String username);

  /**
   * 校验当前 6 位码，确认绑定成功
   */
  boolean confirmBind(String username, String code);

  /**
   * 用户名 + 动态码登录，成功返回 JWT，失败返回 null；ip 用于 IP 维度防爆破限流
   */
  String login(String username, String code, String ip);

  /**
   * 当前用户是否已绑定动态码
   */
  boolean isBound(String username);

  /**
   * 解除当前用户的动态码绑定
   */
  boolean unbindOtp(String username);

  /**
   * 当前时间窗剩余秒数
   */
  long getRemainSeconds();
}
