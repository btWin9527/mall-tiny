package com.macro.mall.tiny.service.impl;

import com.macro.mall.tiny.service.UmsAdminAuditService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 审计日志实现：写入 ums_admin_audit_log；审计失败不影响登录/绑定流程。
 */
@Service
@RequiredArgsConstructor
public class UmsAdminAuditServiceImpl implements UmsAdminAuditService {
  private static final Logger LOGGER = LoggerFactory.getLogger(UmsAdminAuditServiceImpl.class);
  private static final String INSERT_SQL = "INSERT INTO ums_admin_audit_log "
          + "(admin_username, event, success, ip, detail) VALUES (?, ?, ?, ?, ?)";

  private final JdbcTemplate jdbcTemplate;

  @Override
  public void record(String username, String event, boolean success, String ip, String detail) {
    try {
      jdbcTemplate.update(INSERT_SQL, username, event, success ? 1 : 0, ip, detail);
    } catch (Exception e) {
      LOGGER.warn("审计日志写入失败 event:{} username:{}", event, username, e);
    }
  }
}
