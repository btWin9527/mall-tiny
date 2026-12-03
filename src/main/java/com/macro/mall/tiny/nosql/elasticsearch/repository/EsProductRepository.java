package com.macro.mall.tiny.nosql.elasticsearch.repository;

import com.macro.mall.tiny.nosql.elasticsearch.document.EsProduct;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * @author Administrator
 * @description
 * @date 2026/12/2
 */
public interface EsProductRepository extends ElasticsearchRepository<EsProduct, Long> {
  /**
   * 搜索查询
   *
   * @param name     商品名称
   * @param subTitle 商品标题
   * @param keywords 商品关键字
   * @param page     分页信息
   * @return
   */
  Page<EsProduct> findByNameOrSubTitleOrKeywords(String name, String subTitle, String keywords, Pageable page);
}
