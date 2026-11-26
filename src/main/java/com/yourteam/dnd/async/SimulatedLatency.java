package com.yourteam.dnd.async;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Імітує тривалість повільного зовнішнього виклику (SMTP, генерація PDF, HTTP API).
 * Затримка задається в application.yml: app.async.simulated-latency-ms (за замовчуванням 1000 мс).
 */
@Component
public class SimulatedLatency {

    private final long millis;

    public SimulatedLatency(@Value("${app.async.simulated-latency-ms:1000}") long millis) {
        this.millis = millis;
    }

    public void pause() {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Очікування повільного виклику перервано", e);
        }
    }
}
