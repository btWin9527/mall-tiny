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
}
