package com.macro.mall.tiny.service;

import com.macro.mall.tiny.nosql.mongodb.document.MemberReadHistory;

import java.util.List;

/**
 * @author Administrator
 * @description
 * @date 2026/12/4
 */
public interface MemberReadHistoryService {
  int create(MemberReadHistory memberReadHistory);

  int delete(List<String> ids);

  List<MemberReadHistory> list(Long memberId);
}
