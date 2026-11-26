package com.yourteam.dnd.async;

/** Відправник листів. Реальну SMTP-реалізацію можна підставити замість LoggingMailGateway. */
public interface MailGateway {

    void send(String to, String subject, String body);
}
