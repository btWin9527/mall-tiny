package com.macro.mall.tiny.nosql.mongodb.document;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

/**
 * 会员商品浏览记录（MongoDB 文档）。
 */
@Data
@EqualsAndHashCode
@Document(collection = "member_read_history")
public class MemberReadHistory {
  @Id
  private String id;
  @Indexed
  private Long memberId;
  private String memberNickname;
  private String memberIcon;
  @Indexed
  private Long productId;
  private String productName;
  private String productPic;
  private String productSubTitle;
  private String productPrice;
  private Date createTime;
}
