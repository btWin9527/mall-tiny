package com.macro.mall.tiny.common.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 通用接口返回对象。Controller 统一返回该类型，
 * 通过 success / failed 静态工厂方法构造，避免直接 new。
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@Schema(description = "通用响应结果")
public class CommonResult<T> {
  @Schema(description = "状态码：200=成功，500=失败，404=参数校验失败，401=未登录，403=未授权")
  private long code;
  @Schema(description = "提示信息")
  private String message;
  @Schema(description = "响应数据")
  private T data;

  /** 所有工厂方法的唯一出口：按错误码和数据构造结果 */
  private static <T> CommonResult<T> of(IErrorCode errorCode, T data) {
    return new CommonResult<>(errorCode.getCode(), errorCode.getMessage(), data);
  }

  /** 自定义提示信息的出口 */
  private static <T> CommonResult<T> of(IErrorCode errorCode, String message, T data) {
    return new CommonResult<>(errorCode.getCode(), message, data);
  }

  public static <T> CommonResult<T> success(T data) {
    return of(ResultCode.SUCCESS, data);
  }

  public static <T> CommonResult<T> success(T data, String message) {
    return of(ResultCode.SUCCESS, message, data);
  }

  public static <T> CommonResult<T> failed(IErrorCode errorCode) {
    return of(errorCode, null);
  }

  public static <T> CommonResult<T> failed(String message) {
    return of(ResultCode.FAILED, message, null);
  }

  public static <T> CommonResult<T> failed() {
    return failed(ResultCode.FAILED);
  }

  public static <T> CommonResult<T> validateFailed() {
    return failed(ResultCode.VALIDATE_FAILED);
  }

  public static <T> CommonResult<T> validateFailed(String message) {
    return of(ResultCode.VALIDATE_FAILED, message, null);
  }

  public static <T> CommonResult<T> unauthorized(T data) {
    return of(ResultCode.UNAUTHORIZED, data);
  }

  public static <T> CommonResult<T> forbidden(T data) {
    return of(ResultCode.FORBIDDEN, data);
  }
}
