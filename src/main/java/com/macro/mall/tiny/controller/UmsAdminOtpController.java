package com.macro.mall.tiny.controller;

import com.macro.mall.tiny.common.api.CommonResult;
import com.macro.mall.tiny.domain.AdminUserDetails;
import com.macro.mall.tiny.service.UmsAdminOtpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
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

  @Value("${jwt.tokenHead}")
  private String tokenHead;

  @Value("${otp.issuer:mall-tiny}")
  private String issuer;

  @Value("${otp.step-seconds}")
  private long stepSeconds;

  @Operation(summary = "动态码配置", description = "返回服务端时间步长，供客户端同步本地算码周期")
  @GetMapping("/otp/config")
  public CommonResult<OtpConfigVo> config() {
    return CommonResult.success(new OtpConfigVo(stepSeconds));
  }

  @Operation(summary = "申请绑定", description = "为当前登录用户生成随机密钥并返回 otpauth 绑定串，需携带 JWT")
  @PostMapping("/otp/bind/request")
  public CommonResult<BindVo> bindRequest(@AuthenticationPrincipal AdminUserDetails user) {
    LOGGER.info("bindOtp:{}", user.getUsername());
    String secret = otpService.bindOtp(user.getUsername());
    if (secret == null) {
      return CommonResult.failed("绑定失败");
    }
    String label = URLEncoder.encode(issuer + ":" + user.getUsername(), StandardCharsets.UTF_8);
    String otpauthUri = "otpauth://totp/" + label
            + "?secret=" + secret
            + "&issuer=" + URLEncoder.encode(issuer, StandardCharsets.UTF_8)
            + "&algorithm=SHA1&digits=6&period=" + stepSeconds;
    return CommonResult.success(new BindVo(secret, otpauthUri, otpService.getRemainSeconds(), stepSeconds));
  }

  @Operation(summary = "确认绑定", description = "用 App 当前 6 位码确认绑定已生效，需携带 JWT")
  @PostMapping("/otp/bind/confirm")
  public CommonResult<Void> bindConfirm(@AuthenticationPrincipal AdminUserDetails user,
                                        @Parameter(description = "确认参数") @RequestBody ConfirmParam param) {
    LOGGER.debug("confirmBind:{}", user.getUsername());
    if (!otpService.confirmBind(user.getUsername(), param.getCode())) {
      return CommonResult.validateFailed("动态码错误");
    }
    return CommonResult.success(null);
  }

  @Operation(summary = "绑定状态", description = "查询当前用户是否已绑定动态码，需携带 JWT")
  @GetMapping("/otp/status")
  public CommonResult<BindStatusVo> status(@AuthenticationPrincipal AdminUserDetails user) {
    return CommonResult.success(new BindStatusVo(
            otpService.isBound(user.getUsername()), otpService.getRemainSeconds()));
  }

  @Operation(summary = "解除绑定", description = "清空当前用户密钥并清理 Redis 状态，需携带 JWT")
  @PostMapping("/otp/unbind")
  public CommonResult<Void> unbind(@AuthenticationPrincipal AdminUserDetails user) {
    LOGGER.info("unbindOtp:{}", user.getUsername());
    if (!otpService.unbindOtp(user.getUsername())) {
      return CommonResult.validateFailed("未绑定动态码");
    }
    return CommonResult.success(null);
  }

  @Operation(summary = "动态码登录", description = "校验用户名与 App 本地生成的 6 位码，成功返回 Bearer JWT")
  @PostMapping("/login/otp")
  public CommonResult<String> loginOtp(
          @Parameter(description = "动态码登录参数") @RequestBody OtpLoginParam loginParam) {
    LOGGER.debug("loginOtp:{}", loginParam.getUsername());
    String token = otpService.login(loginParam.getUsername(), loginParam.getCode());
    if (token == null) {
      return CommonResult.validateFailed("用户名或动态码错误");
    }
    return CommonResult.success(tokenHead + " " + token);
  }

  /** 动态码配置响应 */
  @Data
  public static class OtpConfigVo {
    private final long periodSeconds;

    public OtpConfigVo(long periodSeconds) {
      this.periodSeconds = periodSeconds;
    }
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
