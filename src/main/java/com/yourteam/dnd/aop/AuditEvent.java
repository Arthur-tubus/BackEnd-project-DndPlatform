package com.yourteam.dnd.aop;

/** Один запис журналу аудиту. */
public record AuditEvent(String action, String outcome, String user, String method, String detail) {
}
