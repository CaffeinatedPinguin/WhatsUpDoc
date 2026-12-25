package dev.whatsupdoc.notifications;

import dev.whatsupdoc.settings.ChannelSettings;
import dev.whatsupdoc.settings.ChannelType;

/** One kind of notification target; a new kind is a new class and a new {@link ChannelType}. */
public interface NotificationChannel {

    ChannelType type();

    Delivery deliver(ChannelSettings settings, Alert alert);
}
