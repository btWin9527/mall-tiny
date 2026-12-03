package com.macro.mall.tiny.controller;

import com.macro.mall.tiny.common.api.CommonResult;
import com.macro.mall.tiny.nosql.elasticsearch.document.EsProduct;
import com.macro.mall.tiny.service.EsProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.function.Supplier;

/**
 * 商品 Elasticsearch 搜索管理：ES 未启动时只在调用本组接口时提示。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "EsProductController", description = "Elasticsearch商品管理")
@RequestMapping("/esProduct")
public class EsProductController {
  private static final Logger LOGGER = LoggerFactory.getLogger(EsProductController.class);
  private static final String ES_HINT = "Elasticsearch 服务不可用，请先启动本地 ES 服务（localhost:9200）";

  private final EsProductService esProductService;

  @Operation(summary = "导入全部商品", description = "把数据库商品全量导入 ES，返回导入数量")
  @PostMapping("/importAll")
  public CommonResult<Integer> importAll() {
    return call(() -> {
      int count = esProductService.importAll();
      LOGGER.debug("导入全部商品到ES:{}", count);
      return CommonResult.success(count);
    });
  }

  @Operation(summary = "删除商品", description = "根据 id 从 ES 删除商品")
  @PostMapping("/delete/{id}")
  public CommonResult<Void> delete(@Parameter(description = "商品id") @PathVariable("id") Long id) {
    return call(() -> {
      esProductService.delete(id);
      LOGGER.debug("删除ES商品:{}", id);
      return CommonResult.success(null);
    });
  }

  @Operation(summary = "批量删除商品", description = "根据 id 列表批量从 ES 删除商品")
  @PostMapping("/delete/batch")
  public CommonResult<Void> deleteBatch(
      @Parameter(description = "商品id列表") @RequestParam(value = "ids") List<Long> ids) {
    return call(() -> {
      esProductService.delete(ids);
      LOGGER.debug("批量删除ES商品:{}", ids.size());
      return CommonResult.success(null);
    });
  }

  @Operation(summary = "创建商品", description = "根据 id 把单个商品写入 ES")
  @PostMapping("/create/{id}")
  public CommonResult<EsProduct> create(@Parameter(description = "商品id") @PathVariable("id") Long id) {
    return call(() -> {
      EsProduct esProduct = esProductService.create(id);
      LOGGER.debug("创建ES商品:{}", id);
      if (esProduct != null) {
        return CommonResult.success(esProduct);
      }
      return CommonResult.failed("操作失败");
    });
  }

  @Operation(summary = "简单搜索", description = "按关键字搜索商品，返回分页结果")
  @GetMapping("/search/simple")
  public CommonResult<Page<EsProduct>> search(
      @Parameter(description = "搜索关键字") @RequestParam(value = "keyword", required = false) String keyword,
      @Parameter(description = "页码") @RequestParam(value = "pageNum", defaultValue = "0") Integer pageNum,
      @Parameter(description = "每页条数") @RequestParam(value = "pageSize", defaultValue = "5") Integer pageSize) {
    LOGGER.info("搜索ES商品:{}", keyword);
    return call(() -> CommonResult.success(esProductService.search(keyword, pageNum, pageSize)));
  }

  /** ES 未启动时只在调用本组接口时返回明确提示 */
  private <T> CommonResult<T> call(Supplier<CommonResult<T>> supplier) {
    try {
      return supplier.get();
    } catch (Exception e) {
      LOGGER.warn("ES 调用失败:{}", e.getMessage());
      return CommonResult.failed(ES_HINT);
    }
  }
}
