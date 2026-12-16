package com.koda.kodacinema.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.koda.kodacinema.common.filter.CorrelationIdFilter;
import com.koda.kodacinema.common.interceptor.HandlerLoggingInterceptor;

import lombok.RequiredArgsConstructor;

@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
@EnableConfigurationProperties(CorsProperties.class)
public class WebMvcConfiguration implements WebMvcConfigurer {
  private final HandlerLoggingInterceptor interceptor;
  private final CorsProperties corsProperties;

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(interceptor).addPathPatterns("/api/v1/**").order(0);
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/api/v1/**")
        .allowedOrigins(corsProperties.allowedOrigins().toArray(String[]::new))
        .allowedMethods("GET", "HEAD", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
        .allowedHeaders(HttpHeaders.AUTHORIZATION, HttpHeaders.ACCEPT, HttpHeaders.CONTENT_TYPE,
            CorrelationIdFilter.HEADER_NAME)
        .exposedHeaders(HttpHeaders.CONTENT_DISPOSITION, HttpHeaders.LOCATION, CorrelationIdFilter.HEADER_NAME)
        .allowCredentials(false)
        .maxAge(600);
  }
}