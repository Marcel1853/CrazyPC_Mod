package de.marcel1853.crazypc.enet;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.List;

/** Briefkasten eines Funkmasts: hebt Nachrichten auf, bis der Empfänger erreichbar ist. */
final class RadioMail {
    private record Mail(EnetNetwork.Message message, long expires) {
    }

    private final ArrayDeque<Mail> mails = new ArrayDeque<>();

    void add(EnetNetwork.Message m, long now) {
        if (mails.size() >= RadioBlockEntity.MAIL_MAX) mails.poll();
        mails.add(new Mail(m, now + RadioBlockEntity.MAIL_TICKS));
    }

    int size() {
        return mails.size();
    }

    void deliver(RadioBlockEntity from, long now) {
        for (Iterator<Mail> it = mails.iterator(); it.hasNext(); ) {
            Mail mail = it.next();
            if (mail.expires < now) {
                it.remove();
                continue;
            }
            // Briefe gehen immer an einen bestimmten Computer: zugestellt, sobald ihn einer bekommen hat
            if (EnetNetwork.transmit(null, List.of(from), mail.message, false) > 0) it.remove();
        }
    }
}
