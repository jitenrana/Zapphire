package com.zaphire2.applicationservice.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignConfig {

    @Bean
    public RequestInterceptor requestInterceptor() {
        return requestTemplate -> {
            requestTemplate.header("X-Auth-User", "system");
            requestTemplate.header("X-Auth-Role", "ADMIN");
        };
    }
}