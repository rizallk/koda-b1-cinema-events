package com.koda.kodacinema.common.filter;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class CorrelationIdFilter extends OncePerRequestFilter {
  public static final String HEADER_NAME = "X-Correlation-ID";
  public static final String MDC_KEY = "correlationId";

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String incomingId = request.getHeader(HEADER_NAME);
    String correlationId = (incomingId != null && !incomingId.isBlank())
        ? incomingId.strip()
        : UUID.randomUUID().toString();

    String previousValue = MDC.get(MDC_KEY);
    response.setHeader(HEADER_NAME, correlationId);
    MDC.put(MDC_KEY, correlationId);

    try {
      filterChain.doFilter(request, response);
    } finally {
      if (previousValue == null) {
        MDC.remove(MDC_KEY);
      } else {
        MDC.put(MDC_KEY, previousValue);
      }
    }
  }
}
