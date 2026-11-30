package com.macro.mall.tiny.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI（Swagger）文档配置，基于 springdoc-openapi，兼容 Spring Boot 4。
 * 启动后：Swagger UI 访问 /swagger-ui.html；OpenAPI JSON 访问 /v3/api-docs。
 */
@Configuration
public class OpenApiConfig {

  /** 定义文档元信息：标题、描述、联系人、版本 */
  @Bean
  public OpenAPI customOpenAPI() {
    return new OpenAPI().info(new Info()
        .title("SwaggerUI演示")
        .description("mall-tiny")
        .contact(new Contact().name("macro"))
        .version("1.0"));
  }

  /** 限定只扫描 controller 包下的接口生成文档 */
  @Bean
  public GroupedOpenApi brandApi() {
    return GroupedOpenApi.builder()
        .group("mall-tiny")
        .packagesToScan("com.macro.mall.tiny.controller")
        .pathsToMatch("/**")
        .build();
  }
}
