package com.macro.mall.tiny.nosql.elasticsearch.document;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.Setting;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 商品 ES 文档：不需分词的字段用 Keyword，需要中文分词的用 Text 并指定 analyzer。
 * 本机 ES 只装了 analysis-smartcn 插件，没有 IK，因此用 smartcn 与已有索引保持一致。
 */
@Data
@EqualsAndHashCode
// 不在启动时自动创建索引，避免本地未启动 ES 时阻塞整个应用
@Document(indexName = "pms", createIndex = false)
@Setting(shards = 1, replicas = 1)
public class EsProduct implements Serializable {
  private static final long serialVersionUID = -1L;

  @Id
  private Long id;
  @Field(type = FieldType.Keyword)
  private String productSn;
  private Long brandId;
  @Field(type = FieldType.Keyword)
  private String brandName;
  private Long productCategoryId;
  @Field(type = FieldType.Keyword)
  private String productCategoryName;
  private String pic;
  @Field(analyzer = "smartcn", type = FieldType.Text)
  private String name;
  @Field(analyzer = "smartcn", type = FieldType.Text)
  private String subTitle;
  @Field(analyzer = "smartcn", type = FieldType.Text)
  private String keywords;
  private BigDecimal price;
  private Integer sale;
  private Integer newStatus;
  private Integer recommandStatus;
  private Integer stock;
  private Integer promotionType;
  private Integer sort;
  @Field(type = FieldType.Nested)
  private List<EsProductAttributeValue> attrValueList;
}
