package com.macro.mall.tiny.common.api;

/**
 * 错误码接口。新增状态码枚举时需实现它，CommonResult.failed(IErrorCode) 依赖该接口取值。
 */
public interface IErrorCode {
  /** 状态码 */
  long getCode();

  /** 提示信息 */
  String getMessage();
}
