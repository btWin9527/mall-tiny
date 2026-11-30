package com.macro.mall.tiny.service.impl;

import com.github.pagehelper.PageHelper;
import com.macro.mall.tiny.mbg.mapper.PmsBrandMapper;
import com.macro.mall.tiny.mbg.model.PmsBrand;
import com.macro.mall.tiny.mbg.model.PmsBrandExample;
import com.macro.mall.tiny.service.PmsBrandService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 品牌业务实现层。只负责业务逻辑和事务边界，数据库访问交给 MBG 生成的 Mapper。
 * 新增业务方法时：先在 Service 接口声明，再在这里实现并加 @Override。
 *
 * 依赖注入采用构造器注入（@RequiredArgsConstructor + final 字段），与 Controller 保持一致：
 * - 依赖不可变、对象创建时即完整，避免运行时空指针
 * - 便于单元测试（可直接 new 并传入 mock Mapper，无需启动 Spring 容器）
 * - Spring 4.3+ 单个构造器可省略 @Autowired，这里由 Lombok 生成构造器
 *
 * 版本兼容性（构造器注入并非新版本专属）：
 * - Java 8 + Spring Boot 2.x（底层 Spring 5.x）：完全支持本写法，@Autowired 可省略，推荐照此写
 * - Java 8 + Spring Boot 1.5.x（底层 Spring 4.3）：同样支持（4.3 起单构造器可省略 @Autowired）
 * - Spring Boot 3.x / 4.x（要求 Java 17+）：本写法是官方推荐，@Autowired 字段注入被标记为不推荐
 * - 只有 Spring 4.2 及以下（Spring Boot 1.2 及更老）才必须在构造器上显式写 @Autowired；
 *   那种老版本如今几乎不再使用，遇到时改用 @Autowired 构造器注入即可，仍不建议字段注入
 * 简言之：写法与 Java 版本无关，取决于 Spring 版本；Spring 4.3+（2016 年起）都可省略 @Autowired
 */
@Service
@RequiredArgsConstructor
public class PmsBrandServiceImpl implements PmsBrandService {
  private final PmsBrandMapper brandMapper;

  @Override
  public List<PmsBrand> listAllBrand() {
    return brandMapper.selectByExample(new PmsBrandExample());
  }

  @Override
  public int createBrand(PmsBrand brand) {
    return brandMapper.insert(brand);
  }


  @Override
  public int updateBrand(Long id, PmsBrand brand) {
    brand.setId(id);
    return brandMapper.updateByPrimaryKey(brand);
  }

  @Override
  public int deleteBrand(Long id) {
    return brandMapper.deleteByPrimaryKey(id);
  }

  @Override
  public List<PmsBrand> listBrand(int pageNum, int pageSize) {
    PageHelper.startPage(pageNum, pageSize);
    return brandMapper.selectByExample(new PmsBrandExample());
  }

  @Override
  public PmsBrand getBrand(Long id) {
    return brandMapper.selectByPrimaryKey(id);
  }
}
