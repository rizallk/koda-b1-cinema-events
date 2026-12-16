package com.koda.kodacinema.common.aspect;

import java.util.concurrent.TimeUnit;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Aspect
@Component
public class ExecutionTimeAspect {

  private static final long SLOW_METHOD_THRESHOLD_MS = 5;

  @Around("@annotation(com.koda.kodacinema.common.aspect.TrackExecutionTime)")
  public Object measure(ProceedingJoinPoint joinPoint) throws Throwable {
    long startTime = System.nanoTime();
    String methodName = joinPoint
        .getSignature()
        .toShortString();

    boolean returnNormally = false;

    try {
      Object result = joinPoint.proceed();
      returnNormally = true;
      return result;
    } finally {
      long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);
      String outcome = returnNormally ? "RETURN" : "THREW_EXCEPTION";

      if (durationMs >= SLOW_METHOD_THRESHOLD_MS) {
        log.warn("[AOP] Slow method: method={}, durationMs={}, outcome={}", methodName, durationMs, outcome);
      } else {
        log.debug("[AOP] Method Finished: method={}, durationMs={}, outcome={}", methodName, durationMs, outcome);
      }
    }
  }
}
