package com.macro.mall.tiny.service.impl;

import com.macro.mall.tiny.dao.EsProductDao;
import com.macro.mall.tiny.nosql.elasticsearch.document.EsProduct;
import com.macro.mall.tiny.nosql.elasticsearch.repository.EsProductRepository;
import com.macro.mall.tiny.service.EsProductService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品 Elasticsearch 搜索服务实现。
 */
@Service
@RequiredArgsConstructor
public class EsProductServiceImpl implements EsProductService {
  private static final Logger LOGGER = LoggerFactory.getLogger(EsProductServiceImpl.class);

  private final EsProductRepository productRepository;
  private final EsProductDao productDao;

  @Override
  public int importAll() {
    List<EsProduct> esProductList = productDao.getAllEsProductList(null);
    Iterable<EsProduct> saved = productRepository.saveAll(esProductList);
    int count = 0;
    for (EsProduct ignored : saved) {
      count++;
    }
    LOGGER.debug("导入全部商品到ES:{}", count);
    return count;
  }

  @Override
  public void delete(Long id) {
    productRepository.deleteById(id);
    LOGGER.debug("从ES删除商品:{}", id);
  }

  @Override
  public EsProduct create(Long id) {
    List<EsProduct> esProductList = productDao.getAllEsProductList(id);
    if (CollectionUtils.isEmpty(esProductList)) {
      LOGGER.debug("创建ES商品失败，商品不存在:{}", id);
      return null;
    }
    EsProduct result = productRepository.save(esProductList.get(0));
    LOGGER.debug("创建ES商品:{}", id);
    return result;
  }

  @Override
  public void update(Long id) {
    List<EsProduct> esProductList = productDao.getAllEsProductList(id);
    if (!CollectionUtils.isEmpty(esProductList)) {
      productRepository.save(esProductList.get(0));
      LOGGER.debug("更新ES商品:{}", id);
    }
  }

  @Override
  public void delete(List<Long> ids) {
    if (!CollectionUtils.isEmpty(ids)) {
      List<EsProduct> esProductList = new ArrayList<>();
      for (Long id : ids) {
        EsProduct esProduct = new EsProduct();
        esProduct.setId(id);
        esProductList.add(esProduct);
      }
      productRepository.deleteAll(esProductList);
      LOGGER.debug("批量从ES删除商品:{}", ids.size());
    }
  }

  @Override
  public Page<EsProduct> search(String keyword, Integer pageNum, Integer pageSize) {
    Pageable pageable = PageRequest.of(pageNum, pageSize);
    Page<EsProduct> page = productRepository.findByNameOrSubTitleOrKeywords(keyword, keyword, keyword, pageable);
    LOGGER.info("搜索ES商品:{}", keyword);
    return page;
  }
}
