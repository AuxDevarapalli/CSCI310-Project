package com.team04.splitsmart.viewmodel;

import com.team04.splitsmart.model.Reminder;
import com.team04.splitsmart.model.User;

import java.util.Objects;

/** One row of the reminders inbox: the reminder plus the sender's profile, once loaded. */
public class ReminderItem {
    private final Reminder reminder;
    private final User sender;

    public ReminderItem(Reminder reminder, User sender) {
        this.reminder = reminder;
        this.sender = sender;
    }

    public Reminder getReminder() {
        return reminder;
    }

    /** {@code null} until the sender's profile has loaded. */
    public User getSender() {
        return sender;
    }

    /** The sender's name, or a neutral placeholder while it loads. */
    public String getSenderName() {
        return sender == null || sender.getName().isEmpty() ? "A group member" : sender.getName();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReminderItem)) return false;
        ReminderItem other = (ReminderItem) o;
        return reminder.equals(other.reminder) && Objects.equals(sender, other.sender);
    }

    @Override
    public int hashCode() {
        return Objects.hash(reminder, sender);
    }
}
