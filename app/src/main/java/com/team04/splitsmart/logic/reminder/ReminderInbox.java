package com.team04.splitsmart.logic.reminder;

import com.team04.splitsmart.model.Reminder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Sorting, counting and filtering of payment reminders (Project 2.5). Pure Java, so it runs in
 * plain JUnit tests; the ViewModels use it for the inbox, the unread badge and the "Reminded"
 * note on the balance page.
 */
public final class ReminderInbox {

    /** Newest first; reminders sent in the same millisecond fall back to their id. */
    private static final Comparator<Reminder> NEWEST_FIRST = (a, b) -> {
        int byTime = Long.compare(b.getCreatedAt(), a.getCreatedAt());
        if (byTime != 0) {
            return byTime;
        }
        String idA = a.getId() == null ? "" : a.getId();
        String idB = b.getId() == null ? "" : b.getId();
        return idA.compareTo(idB);
    };

    private ReminderInbox() {
    }

    /** A sorted copy, newest first. {@code null} counts as an empty list. */
    public static List<Reminder> newestFirst(List<Reminder> reminders) {
        List<Reminder> sorted = reminders == null ? new ArrayList<>() : new ArrayList<>(reminders);
        sorted.sort(NEWEST_FIRST);
        return sorted;
    }

    /** How many reminders have not been read yet (the number on the home-screen badge). */
    public static int unreadCount(List<Reminder> reminders) {
        int count = 0;
        if (reminders != null) {
            for (Reminder reminder : reminders) {
                if (!reminder.isRead()) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Newest first; with {@code unreadOnly}, only the reminders that are still unread. */
    public static List<Reminder> filter(List<Reminder> reminders, boolean unreadOnly) {
        List<Reminder> result = new ArrayList<>();
        for (Reminder reminder : newestFirst(reminders)) {
            if (!unreadOnly || !reminder.isRead()) {
                result.add(reminder);
            }
        }
        return result;
    }

    /** Ids of the unread reminders, for "Mark all as read". */
    public static List<String> unreadIds(List<Reminder> reminders) {
        List<String> ids = new ArrayList<>();
        if (reminders != null) {
            for (Reminder reminder : reminders) {
                if (!reminder.isRead() && reminder.getId() != null) {
                    ids.add(reminder.getId());
                }
            }
        }
        return ids;
    }

    /** Each distinct sender, in the order they first appear (for loading their names). */
    public static List<String> senderIds(List<Reminder> reminders) {
        Set<String> ids = new LinkedHashSet<>();
        if (reminders != null) {
            for (Reminder reminder : reminders) {
                if (reminder.getSenderId() != null) {
                    ids.add(reminder.getSenderId());
                }
            }
        }
        return new ArrayList<>(ids);
    }

    /**
     * For the balance page: when the sender last reminded each member of one group, as
     * recipient id -> time sent. Reminders from other groups or other senders are ignored.
     */
    public static Map<String, Long> lastSentByRecipient(List<Reminder> reminders, String senderId,
                                                        String groupId) {
        Map<String, Long> latest = new HashMap<>();
        if (reminders == null || senderId == null || groupId == null) {
            return latest;
        }
        for (Reminder reminder : reminders) {
            if (!reminder.isSentBy(senderId) || !groupId.equals(reminder.getGroupId())
                    || reminder.getRecipientId() == null) {
                continue;
            }
            Long previous = latest.get(reminder.getRecipientId());
            if (previous == null || reminder.getCreatedAt() > previous) {
                latest.put(reminder.getRecipientId(), reminder.getCreatedAt());
            }
        }
        return latest;
    }
}
