package com.macro.mall.tiny.dao;

import com.macro.mall.tiny.nosql.elasticsearch.document.EsProduct;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author Administrator
 * @description
 * @date 2026/12/2
 */
public interface EsProductDao {
  List<EsProduct> getAllEsProductList(@Param("id") Long id);
}
