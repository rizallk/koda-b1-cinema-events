package com.koda.kodacinema.common.interceptor;

import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class HandlerLoggingInterceptor implements HandlerInterceptor {
  @Override
  public boolean preHandle(
      HttpServletRequest request,
      HttpServletResponse response,
      Object handler) {
    if (handler instanceof HandlerMethod handlerMethod) {
      String controllerName = handlerMethod
          .getBeanType()
          .getSimpleName();
      String methodName = handlerMethod
          .getMethod()
          .getName();
      log.debug("[INTERCEPTOR] Before handler: {} . {}", controllerName, methodName);
    }
    return true;
  }

  @Override
  public void postHandle(
      HttpServletRequest request,
      HttpServletResponse response,
      Object handler,
      ModelAndView modelAndView) {
    if (handler instanceof HandlerMethod handlerMethod) {
      log.debug("[INTERCEPTOR] After handler: {} . {}", handlerMethod.getBeanType(), handlerMethod.getMethod());
    }
  }

  @Override
  public void afterCompletion(
      HttpServletRequest request,
      HttpServletResponse response,
      Object handler,
      Exception exception) {
    if (exception != null) {
      log.debug("[INTERCEPTOR] After handler: {}", exception.getClass().getSimpleName());
    }

    log.debug("[INTERCEPTOR] MVC Processing complete: status={}", response.getStatus());
  }
}
