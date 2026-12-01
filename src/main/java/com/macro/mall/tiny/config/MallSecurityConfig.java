package com.macro.mall.tiny.config;

import com.macro.mall.tiny.domain.AdminUserDetails;
import com.macro.mall.tiny.service.UmsAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/**
 * 提供 Spring Security 使用的 UserDetailsService，用户信息由 UmsAdminService 提供。
 */
@Configuration
@RequiredArgsConstructor
public class MallSecurityConfig {

  private final UmsAdminService adminService;

  /** 按用户名加载用户，供 JWT 过滤器校验和登录认证使用 */
  @Bean
  public UserDetailsService userDetailsService() {
    return username -> {
      AdminUserDetails admin = adminService.getAdminByUsername(username);
      if (admin == null) {
        throw new UsernameNotFoundException("用户名或密码错误");
      }
      return admin;
    };
  }
}
