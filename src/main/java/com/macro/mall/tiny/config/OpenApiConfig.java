package com.macro.mall.tiny.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI（Swagger）文档配置，基于 springdoc-openapi，兼容 Spring Boot 4。
 * 启动后：Swagger UI 访问 /swagger-ui.html；OpenAPI JSON 访问 /v3/api-docs。
 */
@Configuration
public class OpenApiConfig {
  /** 安全方案名，Swagger UI 的 Authorize 面板与之对应 */
  private static final String SECURITY_SCHEME_NAME = "Authorization";

  /** 定义文档元信息，并声明 Authorization 请求头 */
  @Bean
  public OpenAPI customOpenAPI() {
    OpenAPI openApi = new OpenAPI().info(new Info()
        .title("SwaggerUI演示")
        .description("mall-tiny")
        .contact(new Contact().name("macro"))
        .version("1.0"));
    applySecurity(openApi);
    return openApi;
  }

  /** 全局文档与分组文档都会执行，保证 Swagger UI 出现 Authorize 按钮 */
  @Bean
  public OpenApiCustomizer securityOpenApiCustomizer() {
    return openApi -> applySecurity(openApi);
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

  /** 声明 apiKey 型安全方案，直接把登录返回的「Bearer xxx」整段填进 Authorize */
  private void applySecurity(OpenAPI openApi) {
    if (openApi.getComponents() == null) {
      openApi.setComponents(new Components());
    }
    openApi.getComponents().addSecuritySchemes(SECURITY_SCHEME_NAME,
        new SecurityScheme()
            .type(SecurityScheme.Type.APIKEY)
            .in(SecurityScheme.In.HEADER)
            .name("Authorization")
            .description("填写登录接口返回的完整值，例如 Bearer eyJhbGciOi..."));
    boolean exists = openApi.getSecurity() != null && openApi.getSecurity().stream()
        .anyMatch(requirement -> requirement.containsKey(SECURITY_SCHEME_NAME));
    if (!exists) {
      openApi.addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }
  }
}
