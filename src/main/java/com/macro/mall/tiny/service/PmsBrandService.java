package com.macro.mall.tiny.service;

import com.macro.mall.tiny.mbg.model.PmsBrand;

import java.util.List;

/**
 * 品牌业务接口。新增一组业务时：在 service 包定义接口，在 service.impl 包写实现类并加 @Service。
 * 返回值统一用 CommonResult 包装，分页用 CommonPage 包装。
 */
public interface PmsBrandService {
  /** 查询全部品牌 */
  List<PmsBrand> listAllBrand();

  /** 新增品牌，返回受影响行数 */
  int createBrand(PmsBrand brand);

  /** 按主键更新品牌，返回受影响行数 */
  int updateBrand(Long id, PmsBrand brand);

  /** 按主键删除品牌，返回受影响行数 */
  int deleteBrand(Long id);

  /** 分页查询，pageNum 从 1 开始 */
  List<PmsBrand> listBrand(int pageNum, int pageSize);

  /** 按主键查询单个品牌 */
  PmsBrand getBrand(Long id);
}
