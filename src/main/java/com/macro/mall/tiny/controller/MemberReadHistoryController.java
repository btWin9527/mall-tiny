package com.macro.mall.tiny.controller;

import com.macro.mall.tiny.common.api.CommonResult;
import com.macro.mall.tiny.nosql.mongodb.document.MemberReadHistory;
import com.macro.mall.tiny.service.MemberReadHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author Administrator
 * @description
 * @date 2026/12/4
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "MemberReadHistoryController", description = "会员商品浏览记录管理")
@RequestMapping("member/readHistory")
public class MemberReadHistoryController {
  private final MemberReadHistoryService memberReadHistoryService;

  @PostMapping("/create")
  @Operation(summary = "创建浏览记录", description = "创建浏览记录")
  public CommonResult<Integer> create(@RequestBody MemberReadHistory memberReadHistory) {
    int count = memberReadHistoryService.create(memberReadHistory);
    if (count > 0) {
      return CommonResult.success(count);
    } else {
      return CommonResult.failed();
    }
  }

  @PostMapping("/delete")
  @Operation(summary = "删除浏览记录", description = "删除浏览记录")
  public CommonResult<Integer> delete(@RequestParam("ids") List<String> ids) {
    int count = memberReadHistoryService.delete(ids);
    if (count > 0) {
      return CommonResult.success(count);
    } else {
      return CommonResult.failed();
    }
  }

  @GetMapping("/list")
  @Operation(summary = "分页获取浏览记录", description = "分页获取浏览记录")
  public CommonResult<List<MemberReadHistory>> list(Long memberId) {
    List<MemberReadHistory> memberReadHistoryList = memberReadHistoryService.list(memberId);
    return CommonResult.success(memberReadHistoryList);
  }
}
