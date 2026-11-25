package com.yourteam.dnd.aop;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

import java.time.Clock;

/**
 * Вмикає аспекти на основі проксі (CGLIB, бо сервіси не мають інтерфейсів).
 * Годинник винесено в бін, щоб RateLimitAspect можна було тестувати без реального часу.
 */
@Configuration
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class AopConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
