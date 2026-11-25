package com.yourteam.dnd.aop;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Приймач записів аудиту: окремий логер "AUDIT". Пізніше його можна замінити на запис у БД. */
@Component
public class AuditTrail {

    private static final Logger AUDIT_LOG = LoggerFactory.getLogger("AUDIT");

    public void record(AuditEvent event) {
        AUDIT_LOG.info("action={} outcome={} user={} method={} detail={}",
                event.action(), event.outcome(), event.user(), event.method(), event.detail());
    }
}
