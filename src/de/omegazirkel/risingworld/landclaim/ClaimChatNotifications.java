package de.omegazirkel.risingworld.landclaim;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

import net.risingworld.api.Server;
import net.risingworld.api.objects.Player;

/** Audience for public claim announcements in chat and on land release. */
public enum ClaimChatNotifications {
    ON,
    ADMINS,
    OFF;

    static ClaimChatNotifications parse(String value) {
        if (value == null) {
            return ON;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return ON;
        }
    }

    boolean includes(boolean administrator) {
        return this == ON || (this == ADMINS && administrator);
    }

    void send(Player actor, Function<Player, String> message) {
        forEachRecipient(actor, recipient -> recipient.sendTextMessage(message.apply(recipient)));
    }

    void forEachRecipient(Player actor, Consumer<Player> notify) {
        if (this == OFF) {
            return;
        }
        for (Player recipient : Server.getAllPlayers()) {
            if ((actor == null || !recipient.equals(actor)) && includes(this == ADMINS && recipient.isAdmin())) {
                notify.accept(recipient);
            }
        }
    }
}
