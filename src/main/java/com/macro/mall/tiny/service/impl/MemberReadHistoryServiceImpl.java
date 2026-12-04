package com.macro.mall.tiny.service.impl;

import com.macro.mall.tiny.nosql.mongodb.document.MemberReadHistory;
import com.macro.mall.tiny.nosql.mongodb.repository.MemberReadHistoryRepository;
import com.macro.mall.tiny.service.MemberReadHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author Administrator
 * @description
 * @date 2026/12/4
 */
@Service
@RequiredArgsConstructor
public class MemberReadHistoryServiceImpl implements MemberReadHistoryService {
  private final MemberReadHistoryRepository memberReadHistoryRepository;

  @Override
  public int create(MemberReadHistory memberReadHistory) {
    memberReadHistory.setId(null);
    memberReadHistory.setCreateTime(new Date());
    memberReadHistoryRepository.save(memberReadHistory);
    return 1;
  }

  @Override
  public int delete(List<String> ids) {
    List<MemberReadHistory> deleteList = new ArrayList<>();
    for (String id : ids) {
      MemberReadHistory memberReadHistory = new MemberReadHistory();
      memberReadHistory.setId(id);
      deleteList.add(memberReadHistory);
    }
    memberReadHistoryRepository.deleteAll(deleteList);
    return ids.size();
  }

  @Override
  public List<MemberReadHistory> list(Long memberId) {
    return memberReadHistoryRepository.findByMemberIdOrderByCreateTimeDesc(memberId);
  }
}
