package com.macro.mall.tiny;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 启动类。
 * 组件扫描范围是 com.macro.mall.tiny 及其子包，新增 Controller / Service / Config 请放在该包下。
 */
@SpringBootApplication
public class MallTiny01Application {

  public static void main(String[] args) {
    SpringApplication.run(MallTiny01Application.class, args);
  }

}
