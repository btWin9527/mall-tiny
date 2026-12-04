package com.macro.mall.tiny.nosql.mongodb.repository;

import com.macro.mall.tiny.nosql.mongodb.document.MemberReadHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * 会员商品浏览记录仓库。
 */
public interface MemberReadHistoryRepository extends MongoRepository<MemberReadHistory, String> {
  /**
   * 根据会员 ID 删除浏览记录。
   *
   * @param memberId 会员 ID
   */
  List<MemberReadHistory> findByMemberIdOrderByCreateTimeDesc(Long memberId);
}
