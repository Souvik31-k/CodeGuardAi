package com.codeguard.backend.config;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AsyncConfig {

    @Bean(destroyMethod = "shutdown", name = "specialistExecutor")
    public ExecutorService specialistExecutorService() {
        return Executors.newFixedThreadPool(8);
    }

    @Bean(name = "reviewExecutor")
    public ExecutorService reviewExecutorService() {
        return Executors.newFixedThreadPool(4);
    }

    @Bean(name = "semgrepExecutor")
    public ExecutorService semgrepExecutorService() {
        return Executors.newFixedThreadPool(2);
    }

    @Bean(name = "workSpaceExecutor")
    public ExecutorService workSpaceExecutorService() {
        return Executors.newFixedThreadPool(3);
    }
}
