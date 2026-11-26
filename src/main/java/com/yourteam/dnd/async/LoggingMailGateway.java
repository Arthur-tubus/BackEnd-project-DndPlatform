package com.yourteam.dnd.async;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Імітація відправки листа: повільна (близько секунди) і лише пише в лог. */
@Component
public class LoggingMailGateway implements MailGateway {

    private static final Logger log = LoggerFactory.getLogger(LoggingMailGateway.class);

    private final SimulatedLatency latency;

    public LoggingMailGateway(SimulatedLatency latency) {
        this.latency = latency;
    }

    @Override
    public void send(String to, String subject, String body) {
        latency.pause();
        log.info("Лист надіслано: to={} subject={}", to, subject);
    }
}
