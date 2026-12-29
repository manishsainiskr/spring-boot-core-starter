package com.starter.core.infrastructure.scheduling;

import com.starter.core.config.AppProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@Configuration
@EnableScheduling
@ConditionalOnProperty(
        prefix = "app.features",
        name = "scheduling",
        havingValue = "true",
        matchIfMissing = true)
public class SchedulingConfig {

    @Bean
    public ThreadPoolTaskScheduler taskScheduler(AppProperties appProperties) {
        AppProperties.Scheduling cfg = appProperties.getScheduling();
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(cfg.getPoolSize());
        scheduler.setThreadNamePrefix(cfg.getThreadNamePrefix());
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        scheduler.setAwaitTerminationSeconds(cfg.getAwaitTerminationSeconds());
        return scheduler;
    }
}
