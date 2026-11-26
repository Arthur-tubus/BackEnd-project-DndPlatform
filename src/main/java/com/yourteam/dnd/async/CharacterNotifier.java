package com.yourteam.dnd.async;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Приклад 1, «запустив і забув»: сповіщення про нового персонажа, результат викликаючому коду не потрібен. */
@Component
public class CharacterNotifier {

    private final MailGateway mailGateway;

    public CharacterNotifier(MailGateway mailGateway) {
        this.mailGateway = mailGateway;
    }

    @Async(AsyncExecutorConfig.DOMAIN_EXECUTOR)
    public void notifyCreated(String ownerId, String characterName) {
        mailGateway.send(ownerId, "Створено персонажа",
                "Персонажа «" + characterName + "» успішно створено.");
    }
}
