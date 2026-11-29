package com.macro.mall.tiny.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis 配置：扫描 Mapper 接口并注册为 Spring Bean。
 * 新生成一张表的 Mapper 后，只要放在 com.macro.mall.tiny.mbg.mapper 下就无需改动这里。
 */
@Configuration
@MapperScan({"com.macro.mall.tiny.mbg.mapper", "com.macro.mall.tiny.dao"})
public class MyBatisConfig {
}
