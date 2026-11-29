package com.macro.mall.tiny.controller;

import com.macro.mall.tiny.common.api.CommonPage;
import com.macro.mall.tiny.common.api.CommonResult;
import com.macro.mall.tiny.mbg.model.PmsBrand;
import com.macro.mall.tiny.service.PmsBrandService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 品牌管理接口。写新一组接口时参照本类：
 * 1) 注入 Service 接口；2) 用 @RequestMapping 定义路径与 HTTP 方法；3) 统一返回 CommonResult / CommonPage。
 */
@Controller
@Tag(name = "PmsBrandController", description = "商品品牌管理")
@RequestMapping("/brand")
public class PmsBrandController {
  @Autowired
  private PmsBrandService brandService;

  private static final Logger LOGGER = LoggerFactory.getLogger(PmsBrandController.class);

  /** 查询全部品牌，返回 List */
  @Operation(summary = "查询全部品牌", description = "查询全部品牌，返回品牌列表。使用 BaseResultMap，不含 brandStory 字段。")
  @RequestMapping(value = "/listAll", method = RequestMethod.GET)
  @ResponseBody
  public CommonResult<List<PmsBrand>> getBrandList() {
    return CommonResult.success(brandService.listAllBrand());
  }

  /** 新增品牌，受影响行数为 1 视为成功 */
  @Operation(summary = "新增品牌", description = "新增品牌，请求体为品牌 JSON。无参数校验注解。受影响行数为 1 视为成功。")
  @RequestMapping(value = "/create", method = RequestMethod.POST)
  @ResponseBody
  public CommonResult createBrand(@RequestBody PmsBrand pmsBrand) {
    CommonResult commonResult;
    int count = brandService.createBrand(pmsBrand);
    if (count == 1) {
      commonResult = CommonResult.success(pmsBrand);
      LOGGER.debug("createBrand success:{}", pmsBrand);
    } else {
      commonResult = CommonResult.failed("操作失败");
      LOGGER.debug("createBrand failed:{}", pmsBrand);
    }
    return commonResult;
  }

  /** 按主键更新品牌，路径变量 id 覆盖请求体中的 id */
  @Operation(summary = "按主键更新品牌", description = "按主键更新品牌。路径 id 会覆盖请求体 id；使用 updateByPrimaryKey 全量更新，未传字段会被置为 null。")
  @RequestMapping(value = "/update/{id}", method = RequestMethod.POST)
  @ResponseBody
  public CommonResult updateBrand(@Parameter(description = "品牌主键 ID") @PathVariable("id") Long id,
                                  @RequestBody PmsBrand pmsBrandDto, BindingResult result) {
    CommonResult commonResult;
    int count = brandService.updateBrand(id, pmsBrandDto);
    if (count == 1) {
      commonResult = CommonResult.success(pmsBrandDto);
      LOGGER.debug("updateBrand success:{}", pmsBrandDto);
    } else {
      commonResult = CommonResult.failed("操作失败");
      LOGGER.debug("updateBrand failed:{}", pmsBrandDto);
    }
    return commonResult;
  }

  /** 按主键删除品牌 */
  @Operation(summary = "按主键删除品牌", description = "按主键删除品牌（使用 GET 实现，非典型 RESTful 设计）。受影响行数为 1 视为成功。")
  @RequestMapping(value = "/delete/{id}", method = RequestMethod.GET)
  @ResponseBody
  public CommonResult deleteBrand(@Parameter(description = "品牌主键 ID") @PathVariable("id") Long id) {
    int count = brandService.deleteBrand(id);
    if (count == 1) {
      LOGGER.debug("deleteBrand success :id={}", id);
      return CommonResult.success(null);
    } else {
      LOGGER.debug("deleteBrand failed :id={}", id);
      return CommonResult.failed("操作失败");
    }
  }

  /** 分页查询品牌，Service 中用 PageHelper.startPage，返回 CommonPage */
  @Operation(summary = "分页查询品牌", description = "分页查询品牌，基于 PageHelper 分页。pageNum 默认 1，pageSize 默认 3。")
  @RequestMapping(value = "/list", method = RequestMethod.GET)
  @ResponseBody
  public CommonResult<CommonPage<PmsBrand>> listBrand(@Parameter(description = "页码，从 1 开始") @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                                      @Parameter(description = "每页条数，默认 3") @RequestParam(value = "pageSize", defaultValue = "3") Integer pageSize) {
    List<PmsBrand> brandList = brandService.listBrand(pageNum, pageSize);
    return CommonResult.success(CommonPage.restPage(brandList));
  }

  /** 按主键查询单个品牌 */
  @Operation(summary = "按主键查询单个品牌", description = "按主键查询单个品牌。使用 ResultMapWithBLOBs，包含 brandStory 字段。")
  @RequestMapping(value = "/{id}", method = RequestMethod.GET)
  @ResponseBody
  public CommonResult<PmsBrand> brand(@Parameter(description = "品牌主键 ID") @PathVariable("id") Long id) {
    return CommonResult.success(brandService.getBrand(id));
  }
}
