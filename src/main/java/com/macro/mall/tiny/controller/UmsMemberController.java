package com.macro.mall.tiny.controller;

import com.macro.mall.tiny.common.api.CommonResult;
import com.macro.mall.tiny.service.UmsMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * @author Administrator
 * @description
 * @date 2026/11/30
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "UmsMemberController", description = "会员管理")
@RequestMapping("/sso")
public class UmsMemberController {

  private final UmsMemberService umsMemberService;

  @GetMapping("/getAuthCode")
  @Operation(summary = "获取验证码", description = "获取验证码")
  public CommonResult getAuthCode(@RequestParam String telephone) {
    return umsMemberService.generateAuthCode(telephone);
  }

  @PostMapping("/verifyAuthCode")
  @Operation(summary = "验证验证码", description = "!验证验证码")
  public CommonResult updatePassword(@RequestParam String telephone, @RequestParam String authCode) {
    return umsMemberService.verifyAuthCode(telephone, authCode);
  }
}
