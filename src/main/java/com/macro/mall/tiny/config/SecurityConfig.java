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
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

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
        // 调试页可能由 IDE 预览服务（如 63342 端口）打开，需要放行跨域
        .cors(cors -> cors.configurationSource(corsConfigurationSource()))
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

  /** 调试阶段的 CORS 配置：允许 IDE 预览页等不同源访问后端接口 */
  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOriginPatterns(List.of("*"));
    configuration.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
    configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
    configuration.setExposedHeaders(List.of("Authorization"));
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
  }
}
