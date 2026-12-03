package com.macro.mall.tiny.controller;

import com.macro.mall.tiny.common.api.CommonResult;
import com.macro.mall.tiny.domain.AdminUserDetails;
import com.macro.mall.tiny.domain.UmsResource;
import com.macro.mall.tiny.service.RedisService;
import com.macro.mall.tiny.service.UmsAdminAuditService;
import com.macro.mall.tiny.service.UmsAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 后台用户登录接口：登录返回 JWT，/info 查看当前用户，/resourceList 查看权限资源列表。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "UmsAdminController", description = "后台用户登录管理")
@RequestMapping("/admin")
public class UmsAdminController {
  private static final Logger LOGGER = LoggerFactory.getLogger(UmsAdminController.class);

  private final UmsAdminService adminService;
  private final RedisService redisService;
  private final UmsAdminAuditService auditService;

  @Value("${jwt.tokenHeader}")
  private String tokenHeader;

  @Value("${jwt.tokenHead}")
  private String tokenHead;

  @Value("${jwt.expiration}")
  private Long expiration;

  @Value("${jwt.blacklist.prefix:jwt:blacklist:}")
  private String blacklistPrefix;

  @Operation(summary = "登录", description = "校验用户名密码，成功返回带 Bearer 前缀的 JWT")
  @PostMapping("/login")
  public CommonResult<String> login(@RequestBody LoginParam loginParam, HttpServletRequest request) {
    LOGGER.debug("login:{}", loginParam.getUsername());
    String token = adminService.login(loginParam.getUsername(), loginParam.getPassword());
    String ip = resolveIp(request);
    if (token == null) {
      auditService.record(loginParam.getUsername(), "LOGIN_PASSWORD", false, ip, "用户名或密码错误");
      return CommonResult.validateFailed("用户名或密码错误");
    }
    auditService.record(loginParam.getUsername(), "LOGIN_PASSWORD", true, ip, null);
    return CommonResult.success(tokenHead + " " + token);
  }

  @Operation(summary = "退出登录", description = "把当前 JWT 加入 Redis 黑名单，需携带 Authorization")
  @PostMapping("/logout")
  public CommonResult<Void> logout(HttpServletRequest request) {
    String authHeader = request.getHeader(tokenHeader);
    String prefix = tokenHead + " ";
    if (authHeader != null && authHeader.startsWith(prefix)) {
      String token = authHeader.substring(prefix.length());
      redisService.set(blacklistPrefix + token, 1, expiration);
    }
    SecurityContextHolder.clearContext();
    LOGGER.info("logout");
    return CommonResult.success(null);
  }

  /** 取真实客户端 IP，代理场景优先用 X-Forwarded-For 首个地址 */
  private String resolveIp(HttpServletRequest request) {
    String forwarded = request.getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) {
      return forwarded.split(",")[0].trim();
    }
    return request.getRemoteAddr();
  }

  @Operation(summary = "资源列表", description = "返回权限标识与 URL 的对应关系，需携带 token")
  @PostMapping("/resourceList")
  public CommonResult<List<UmsResource>> resourceList() {
    LOGGER.info("resourceList");
    return CommonResult.success(adminService.getResourceList());
  }

  @Operation(summary = "当前登录用户信息", description = "需携带 Authorization: Bearer <token>")
  @GetMapping("/info")
  public CommonResult<UserInfo> info(@AuthenticationPrincipal AdminUserDetails user) {
    List<String> authorities = user.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .collect(Collectors.toList());
    return CommonResult.success(new UserInfo(user.getUsername(), authorities));
  }

  /** 登录请求体 */
  @Data
  public static class LoginParam {
    private String username;
    private String password;
  }

  /** 当前登录用户信息 */
  @Data
  public static class UserInfo {
    private final String username;
    private final List<String> authorities;

    public UserInfo(String username, List<String> authorities) {
      this.username = username;
      this.authorities = authorities;
    }
  }
}
