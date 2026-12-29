package com.starter.core.config;

import com.starter.core.common.constants.ApiConstants;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

/** Enables automatic ETag / 304 Not Modified support for cacheable GET API responses. */
@Configuration
public class WebPerformanceConfig {

    @Bean
    public FilterRegistrationBean<ShallowEtagHeaderFilter> shallowEtagHeaderFilter() {
        FilterRegistrationBean<ShallowEtagHeaderFilter> registration =
                new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
        registration.addUrlPatterns(
                ApiConstants.ROUTE_SETTINGS + "/public", ApiConstants.ROUTE_PERMISSIONS);
        return registration;
    }
}
