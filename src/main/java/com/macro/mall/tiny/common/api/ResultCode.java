package com.macro.mall.tiny.common.api;

import lombok.Getter;

/**
 * 全局状态码枚举。新增业务状态时按 "code, message" 追加一项即可。
 */
@Getter
public enum ResultCode implements IErrorCode {
  SUCCESS(200, "操作成功"),
  FAILED(500, "操作失败"),
  VALIDATE_FAILED(404, "参数校验失败"),
  UNAUTHORIZED(401, "暂未登录或token已经过期"),
  FORBIDDEN(403, "暂未开通权限");

  private final long code;
  private final String message;

  private ResultCode(long code, String message) {
    this.code = code;
    this.message = message;
  }

}
