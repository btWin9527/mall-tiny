package com.macro.mall.tiny.service;

import com.macro.mall.tiny.nosql.elasticsearch.document.EsProduct;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 商品 Elasticsearch 搜索服务。
 */
public interface EsProductService {
  /**
   * 导入所有商品到 ES
   *
   * @return 导入数量
   */
  int importAll();

  /**
   * 根据 id 删除
   */
  void delete(Long id);

  /**
   * 根据 id 创建
   *
   * @return 创建的商品
   */
  EsProduct create(Long id);

  /**
   * 根据 id 更新
   */
  void update(Long id);

  /**
   * 批量删除商品
   */
  void delete(List<Long> ids);

  /**
   * 搜索商品
   *
   * @return 分页结果
   */
  Page<EsProduct> search(String keyword, Integer pageNum, Integer pageSize);
}
