package com.macro.mall.tiny;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * Spring Boot 启动类。
 * 组件扫描范围是 com.macro.mall.tiny 及其子包，新增 Controller / Service / Config 请放在该包下。
 * 开启缓存功能。
 */
@EnableCaching
@SpringBootApplication
public class MallTinyApplication {

  public static void main(String[] args) {
    SpringApplication.run(MallTinyApplication.class, args);
  }

}
