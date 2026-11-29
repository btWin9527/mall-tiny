package com.macro.mall.tiny.common.api;

import com.github.pagehelper.PageInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;


/**
 * 通用分页返回对象。Service 用 PageHelper.startPage 开启分页，Controller 用 restPage 包装查询结果。
 */
@Setter
@Getter
@Schema(description = "通用分页结果")
public class CommonPage <T>{
  @Schema(description = "当前页码")
  private Integer pageNum;
  @Schema(description = "每页条数")
  private Integer pageSize;
  @Schema(description = "总页数")
  private Integer totalPage;
  @Schema(description = "总记录数")
  private Long total;
  @Schema(description = "当前页数据列表")
  private List<T> list;

  /**
   * 将 PageHelper 分页后的 List 转成带分页信息的返回对象。
   * 注意：必须在 PageHelper.startPage 之后紧跟查询，分页参数才会生效。
   */
  public static <T> CommonPage<T> restPage(List<T> list) {
    CommonPage<T> result = new CommonPage<>();
    PageInfo<T> pageInfo = new PageInfo<>(list);
    result.setTotalPage(pageInfo.getPages());
    result.setTotal(pageInfo.getTotal());
    result.setPageNum(pageInfo.getPageNum());
    result.setPageSize(pageInfo.getPageSize());
    result.setList(pageInfo.getList());
    return result;
  }
}
