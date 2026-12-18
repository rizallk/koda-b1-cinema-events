package com.koda.kodacinema.notification.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(prefix = "kodacinema.notification", name = "reconciliation-enabled", havingValue = "true", matchIfMissing = true)
public class NotificationSchedulingConfig {

}
