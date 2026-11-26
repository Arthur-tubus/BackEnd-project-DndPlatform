package com.yourteam.dnd.async;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/** Приклад 3: виклик зовнішнього сервісу довідки про расу й клас (імітація HTTP API). */
@Component
public class LoreClient {

    private final SimulatedLatency latency;

    public LoreClient(SimulatedLatency latency) {
        this.latency = latency;
    }

    @Async(AsyncExecutorConfig.DOMAIN_EXECUTOR)
    public CompletableFuture<String> fetchLore(String raceName, String className) {
        latency.pause();
        return CompletableFuture.completedFuture(
                "Довідка: " + raceName + " " + className + " — типова пригодницька комбінація.");
    }
}
