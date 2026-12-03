package com.macro.mall.tiny.service;

/**
 * 后台用户审计日志：记录密码登录、动态码登录、绑定、确认、解绑等关键事件。
 */
public interface UmsAdminAuditService {
  /**
   * 写一条审计记录，失败只告警，不影响主流程
   */
  void record(String username, String event, boolean success, String ip, String detail);
}
