package com.macro.mall.tiny.config;

import com.macro.mall.tiny.component.JwtAuthenticationTokenFilter;
import com.macro.mall.tiny.component.RestAuthenticationEntryPoint;
import com.macro.mall.tiny.component.RestfulAccessDeniedHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 配置：白名单放行、无状态会话、JWT 过滤器、统一认证/授权失败响应。
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
  private final RestfulAccessDeniedHandler restfulAccessDeniedHandler;
  private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;
  private final IgnoreUrlsConfig ignoreUrlsConfig;
  private final JwtAuthenticationTokenFilter jwtAuthenticationTokenFilter;

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        // JWT 无状态认证：关闭 CSRF，不创建 HttpSession
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> {
          // 跨域预检请求不需要认证
          auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
          for (String url : ignoreUrlsConfig.getUrls()) {
            auth.requestMatchers(url).permitAll();
          }
          auth.anyRequest().authenticated();
        })
        .exceptionHandling(exceptions -> exceptions
            // 已认证但权限不足
            .accessDeniedHandler(restfulAccessDeniedHandler)
            // 未认证或 token 失效
            .authenticationEntryPoint(restAuthenticationEntryPoint))
        .headers(headers -> headers.cacheControl(cache -> cache.disable()))
        // JWT 过滤器放在 UsernamePasswordAuthenticationFilter 之前，让每个请求先尝试解析 token
        .addFilterBefore(jwtAuthenticationTokenFilter, UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }
}
