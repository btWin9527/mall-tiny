package com.macro.mall.tiny.controller;

import com.macro.mall.tiny.common.api.CommonPage;
import com.macro.mall.tiny.common.api.CommonResult;
import com.macro.mall.tiny.mbg.model.PmsBrand;
import com.macro.mall.tiny.service.PmsBrandService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 品牌管理接口。写新一组接口时参照本类：
 * 1) 构造器注入 Service（@RequiredArgsConstructor + final 字段）；
 * 2) 用 @GetMapping / @PostMapping 定义路径与 HTTP 方法；
 * 3) 统一返回 CommonResult / CommonPage。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "PmsBrandController", description = "商品品牌管理")
@RequestMapping("/brand")
public class PmsBrandController {
  private static final Logger LOGGER = LoggerFactory.getLogger(PmsBrandController.class);

  private final PmsBrandService brandService;

  /**
   * 查询全部品牌，返回 List。缓存到 Redis，key = brand::listAll，命中缓存时不再查数据库
   */
  @Cacheable(value = "brand", key = "'listAll'")
  @Operation(summary = "查询全部品牌", description = "查询全部品牌，返回品牌列表。使用 BaseResultMap，不含 brandStory 字段。")
  @GetMapping("/listAll")
  @PreAuthorize("hasAuthority('pms:brand:listAll')")
  public CommonResult<List<PmsBrand>> getBrandList() {
    LOGGER.info("getBrandList: 缓存未命中，查询数据库");
    return CommonResult.success(brandService.listAllBrand());
  }

  /**
   * 新增品牌，受影响行数为 1 视为成功。成功后清除品牌列表缓存
   */
  @CacheEvict(value = "brand", key = "'listAll'")
  @Operation(summary = "新增品牌", description = "新增品牌，请求体为品牌 JSON。无参数校验注解。受影响行数为 1 视为成功。")
  @PostMapping("/create")
  @PreAuthorize("hasAuthority('pms:brand:create')")
  public CommonResult<PmsBrand> createBrand(@RequestBody PmsBrand pmsBrand) {
    int count = brandService.createBrand(pmsBrand);
    if (count == 1) {
      LOGGER.debug("createBrand success:{}", pmsBrand);
      return CommonResult.success(pmsBrand);
    }
    LOGGER.debug("createBrand failed:{}", pmsBrand);
    return CommonResult.failed("操作失败");
  }

  /**
   * 按主键更新品牌，路径变量 id 覆盖请求体中的 id。成功后清除品牌列表缓存
   */
  @CacheEvict(value = "brand", key = "'listAll'")
  @Operation(summary = "按主键更新品牌", description = "按主键更新品牌。路径 id 会覆盖请求体 id；使用 updateByPrimaryKey 全量更新，未传字段会被置为 null。")
  @PostMapping("/update/{id}")
  @PreAuthorize("hasAuthority('pms:brand:update')")
  public CommonResult<PmsBrand> updateBrand(@Parameter(description = "品牌主键 ID") @PathVariable("id") Long id,
                                            @RequestBody PmsBrand pmsBrandDto) {
    int count = brandService.updateBrand(id, pmsBrandDto);
    if (count == 1) {
      LOGGER.debug("updateBrand success:{}", pmsBrandDto);
      return CommonResult.success(pmsBrandDto);
    }
    LOGGER.debug("updateBrand failed:{}", pmsBrandDto);
    return CommonResult.failed("操作失败");
  }

  /**
   * 按主键删除品牌。成功后清除品牌列表缓存
   */
  @CacheEvict(value = "brand", key = "'listAll'")
  @Operation(summary = "按主键删除品牌", description = "按主键删除品牌（使用 GET 实现，非典型 RESTful 设计）。受影响行数为 1 视为成功。")
  @GetMapping("/delete/{id}")
  @PreAuthorize("hasAuthority('pms:brand:delete')")
  public CommonResult<Void> deleteBrand(@Parameter(description = "品牌主键 ID") @PathVariable("id") Long id) {
    int count = brandService.deleteBrand(id);
    if (count == 1) {
      LOGGER.debug("deleteBrand success :id={}", id);
      return CommonResult.success(null);
    }
    LOGGER.debug("deleteBrand failed :id={}", id);
    return CommonResult.failed("操作失败");
  }

  /**
   * 分页查询品牌，Service 中用 PageHelper.startPage，返回 CommonPage
   */
  @Operation(summary = "分页查询品牌", description = "分页查询品牌，基于 PageHelper 分页。pageNum 默认 1，pageSize 默认 3。")
  @GetMapping("/list")
  @PreAuthorize("hasAuthority('pms:brand:list')")
  public CommonResult<CommonPage<PmsBrand>> listBrand(@Parameter(description = "页码，从 1 开始") @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                      @Parameter(description = "每页条数，默认 3") @RequestParam(value = "pageSize", defaultValue = "3") Integer pageSize) {
    List<PmsBrand> brandList = brandService.listBrand(pageNum, pageSize);
    return CommonResult.success(CommonPage.restPage(brandList));
  }

  /**
   * 按主键查询单个品牌
   */
  @Operation(summary = "按主键查询单个品牌", description = "按主键查询单个品牌。使用 ResultMapWithBLOBs，包含 brandStory 字段。")
  @GetMapping("/{id}")
  public CommonResult<PmsBrand> brand(@Parameter(description = "品牌主键 ID") @PathVariable("id") Long id) {
    return CommonResult.success(brandService.getBrand(id));
  }
}
