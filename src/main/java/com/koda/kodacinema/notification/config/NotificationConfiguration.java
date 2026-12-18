package com.koda.kodacinema.notification.config;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.client.RestClient;

import com.koda.kodacinema.notification.exception.NotificationException;

import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;

@Configuration(proxyBeanMethods = false)
public class NotificationConfiguration {
  @Bean
  RestClient notificationRestClient(
      RestClient.Builder builder,
      NotificationProperties p) {
    var jdk = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(p.connectTimeoutMs()))
        .build();
    var factory = new JdkClientHttpRequestFactory(jdk);
    factory.setReadTimeout(p.readTimeoutMs());
    return builder.baseUrl(p.baseUrl())
        .requestFactory(factory)
        .build();
  }

  @Bean
  Retry notificationGetRetry() {
    var config = RetryConfig.custom()
        .maxAttempts(2)
        .waitDuration(Duration.ofMillis(150))
        .retryOnException(
            ex -> ex instanceof NotificationException e
                && e.getStatus() == HttpStatus.SERVICE_UNAVAILABLE)
        .build();
    return Retry.of("notification-get", config);
  }

  @Bean(name = "notificationTaskExecutor")
  TaskExecutor notificationTaskExecutor() {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(2);
    executor.setMaxPoolSize((4));
    executor.setQueueCapacity(100);
    executor.setThreadNamePrefix("notif-worker-");
    executor.setTaskDecorator(mdcTaskDecorator());
    executor.setWaitForTasksToCompleteOnShutdown(true);
    executor.setAwaitTerminationSeconds(10);
    executor.initialize();
    return executor;
  }

  private TaskDecorator mdcTaskDecorator() {
    return runnable -> {
      Map<String, String> contextMap = MDC.getCopyOfContextMap();

      return () -> {
        Map<String, String> previous = MDC.getCopyOfContextMap();

        try {
          if (contextMap != null) {
            MDC.setContextMap(contextMap);
          } else {
            MDC.clear();
          }
          runnable.run();
        } finally {
          if (previous != null) {
            MDC.setContextMap(previous);
          } else {
            MDC.clear();
          }
        }
      };
    };
  }
}