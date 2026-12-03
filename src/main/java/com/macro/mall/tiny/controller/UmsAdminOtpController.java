package com.macro.mall.tiny.controller;

import com.macro.mall.tiny.common.api.CommonResult;
import com.macro.mall.tiny.domain.AdminUserDetails;
import com.macro.mall.tiny.service.UmsAdminAuditService;
import com.macro.mall.tiny.service.UmsAdminOtpService;
import com.macro.mall.tiny.service.UmsAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 后台动态码接口：绑定设备、确认绑定与用户名 + 动态码登录。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "UmsAdminOtpController", description = "后台动态码管理")
@RequestMapping("/admin")
public class UmsAdminOtpController {
  private static final Logger LOGGER = LoggerFactory.getLogger(UmsAdminOtpController.class);

  private final UmsAdminOtpService otpService;
  private final UmsAdminService adminService;
  private final UmsAdminAuditService auditService;

  @Value("${jwt.tokenHead}")
  private String tokenHead;

  @Value("${otp.issuer:mall-tiny}")
  private String issuer;

  @Value("${otp.step-seconds}")
  private long stepSeconds;

  @Operation(summary = "申请绑定", description = "校验当前密码后生成待确认密钥，确认前不覆盖旧密钥，需携带 JWT")
  @PostMapping("/otp/bind/request")
  public CommonResult<BindVo> bindRequest(@AuthenticationPrincipal AdminUserDetails user,
                                          @Parameter(description = "绑定参数") @RequestBody BindRequestParam param,
                                          HttpServletRequest request) {
    String ip = resolveIp(request);
    if (!adminService.checkPassword(user.getUsername(), param.getPassword())) {
      LOGGER.info("bindOtp 密码校验失败:{}", user.getUsername());
      auditService.record(user.getUsername(), "BIND_REQUEST", false, ip, "密码错误");
      return CommonResult.validateFailed("密码错误");
    }
    LOGGER.info("bindOtp:{}", user.getUsername());
    String secret = otpService.bindOtp(user.getUsername());
    if (secret == null) {
      auditService.record(user.getUsername(), "BIND_REQUEST", false, ip, "生成密钥失败");
      return CommonResult.failed("绑定失败");
    }
    auditService.record(user.getUsername(), "BIND_REQUEST", true, ip, null);
    String label = URLEncoder.encode(issuer + ":" + user.getUsername(), StandardCharsets.UTF_8);
    String otpauthUri = "otpauth://totp/" + label
            + "?secret=" + secret
            + "&issuer=" + URLEncoder.encode(issuer, StandardCharsets.UTF_8)
            + "&algorithm=SHA1&digits=6&period=" + stepSeconds;
    return CommonResult.success(new BindVo(secret, otpauthUri, otpService.getRemainSeconds(), stepSeconds));
  }

  @Operation(summary = "确认绑定", description = "用 App 当前 6 位码确认待确认密钥已生效，需携带 JWT")
  @PostMapping("/otp/bind/confirm")
  public CommonResult<Void> bindConfirm(@AuthenticationPrincipal AdminUserDetails user,
                                        @Parameter(description = "确认参数") @RequestBody ConfirmParam param,
                                        HttpServletRequest request) {
    LOGGER.debug("confirmBind:{}", user.getUsername());
    if (!otpService.confirmBind(user.getUsername(), param.getCode())) {
      auditService.record(user.getUsername(), "BIND_CONFIRM", false, resolveIp(request),
              "动态码错误或绑定申请已过期");
      return CommonResult.validateFailed("动态码错误或绑定申请已过期");
    }
    auditService.record(user.getUsername(), "BIND_CONFIRM", true, resolveIp(request), null);
    return CommonResult.success(null);
  }

  @Operation(summary = "绑定状态", description = "查询当前用户是否已绑定动态码，需携带 JWT")
  @GetMapping("/otp/status")
  public CommonResult<BindStatusVo> status(@AuthenticationPrincipal AdminUserDetails user) {
    return CommonResult.success(new BindStatusVo(
            otpService.isBound(user.getUsername()), otpService.getRemainSeconds()));
  }

  @Operation(summary = "解除绑定", description = "校验当前密码后清空密钥与风控状态，需携带 JWT")
  @PostMapping("/otp/unbind")
  public CommonResult<Void> unbind(@AuthenticationPrincipal AdminUserDetails user,
                                   @Parameter(description = "解绑参数") @RequestBody UnbindParam param,
                                   HttpServletRequest request) {
    String ip = resolveIp(request);
    if (!adminService.checkPassword(user.getUsername(), param.getPassword())) {
      LOGGER.info("unbindOtp 密码校验失败:{}", user.getUsername());
      auditService.record(user.getUsername(), "UNBIND", false, ip, "密码错误");
      return CommonResult.validateFailed("密码错误");
    }
    LOGGER.info("unbindOtp:{}", user.getUsername());
    if (!otpService.unbindOtp(user.getUsername())) {
      auditService.record(user.getUsername(), "UNBIND", false, ip, "未绑定动态码");
      return CommonResult.validateFailed("未绑定动态码");
    }
    auditService.record(user.getUsername(), "UNBIND", true, ip, null);
    return CommonResult.success(null);
  }

  @Operation(summary = "动态码登录", description = "校验用户名与 App 本地生成的 6 位码，成功返回 Bearer JWT")
  @PostMapping("/login/otp")
  public CommonResult<String> loginOtp(
          @Parameter(description = "动态码登录参数") @RequestBody OtpLoginParam loginParam,
          HttpServletRequest request) {
    LOGGER.debug("loginOtp:{}", loginParam.getUsername());
    String ip = resolveIp(request);
    String token = otpService.login(loginParam.getUsername(), loginParam.getCode(), ip);
    if (token == null) {
      auditService.record(loginParam.getUsername(), "LOGIN_OTP", false, ip, "用户名或动态码错误");
      return CommonResult.validateFailed("用户名或动态码错误");
    }
    auditService.record(loginParam.getUsername(), "LOGIN_OTP", true, ip, null);
    return CommonResult.success(tokenHead + " " + token);
  }

  /** 取真实客户端 IP，代理场景优先用 X-Forwarded-For 首个地址 */
  private String resolveIp(HttpServletRequest request) {
    String forwarded = request.getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) {
      return forwarded.split(",")[0].trim();
    }
    return request.getRemoteAddr();
  }

  /** 绑定状态响应 */
  @Data
  public static class BindStatusVo {
    private final boolean bound;
    private final long remainSeconds;

    public BindStatusVo(boolean bound, long remainSeconds) {
      this.bound = bound;
      this.remainSeconds = remainSeconds;
    }
  }

  /** 绑定响应 */
  @Data
  public static class BindVo {
    private final String secret;
    private final String otpauthUri;
    private final long remainSeconds;
    private final long periodSeconds;

    public BindVo(String secret, String otpauthUri, long remainSeconds, long periodSeconds) {
      this.secret = secret;
      this.otpauthUri = otpauthUri;
      this.remainSeconds = remainSeconds;
      this.periodSeconds = periodSeconds;
    }
  }

  /** 绑定申请请求体 */
  @Data
  public static class BindRequestParam {
    private String password;
  }

  /** 解绑请求体 */
  @Data
  public static class UnbindParam {
    private String password;
  }

  /** 绑定确认请求体 */
  @Data
  public static class ConfirmParam {
    private String code;
  }

  /** 动态码登录请求体 */
  @Data
  public static class OtpLoginParam {
    private String username;
    private String code;
  }
}
