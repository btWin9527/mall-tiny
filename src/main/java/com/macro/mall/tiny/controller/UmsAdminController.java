package com.macro.mall.tiny.controller;

import com.macro.mall.tiny.common.api.CommonResult;
import com.macro.mall.tiny.domain.AdminUserDetails;
import com.macro.mall.tiny.domain.UmsResource;
import com.macro.mall.tiny.service.UmsAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

  @Value("${jwt.tokenHead}")
  private String tokenHead;

  @Operation(summary = "登录", description = "校验用户名密码，成功返回带 Bearer 前缀的 JWT")
  @PostMapping("/login")
  public CommonResult<String> login(@RequestBody LoginParam loginParam) {
    LOGGER.debug("login:{}", loginParam.getUsername());
    String token = adminService.login(loginParam.getUsername(), loginParam.getPassword());
    if (token == null) {
      return CommonResult.validateFailed("用户名或密码错误");
    }
    return CommonResult.success(tokenHead + " " + token);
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
