package com.mat.proexpense_backend.configuration;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** A small bounded pool, so a slow email provider can never hold up a request or grow without limit. */
@Configuration
public class NotificationExecutorConfig {

  public static final String NOTIFICATION_EXECUTOR = "notificationExecutor";

  private static final Logger logger = LoggerFactory.getLogger(NotificationExecutorConfig.class);

  @Bean(name = NOTIFICATION_EXECUTOR)
  public Executor notificationExecutor() {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setThreadNamePrefix("notification-");
    executor.setCorePoolSize(2);
    executor.setMaxPoolSize(4);
    executor.setQueueCapacity(200);
    executor.setWaitForTasksToCompleteOnShutdown(true);
    executor.setAwaitTerminationSeconds(10);
    executor.setRejectedExecutionHandler((task, pool) -> logger.warn("Notification dropped: the queue is full"));
    return executor;
  }
}
