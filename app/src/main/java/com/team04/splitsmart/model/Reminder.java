package com.team04.splitsmart.model;

import java.util.Objects;

/**
 * An in-app payment reminder (Project 2.5): a member who is owed money asks another member of the
 * same group to pay them back. The amount is what the recipient owed the sender when the reminder
 * was sent, and the group name is copied so the reminder still makes sense if the group is later
 * renamed or deleted. Only {@link #isRead()} ever changes after it is sent.
 */
public class Reminder {
    /** Longest optional message a sender can add. */
    public static final int MAX_MESSAGE_LENGTH = 200;

    private final String id;
    private final String groupId;
    private final String groupName;
    private final String senderId;
    private final String recipientId;
    private final long amountCents;
    private final String message;
    private final long createdAt;
    private final boolean read;

    public Reminder(String id, String groupId, String groupName, String senderId,
                    String recipientId, long amountCents, String message, long createdAt,
                    boolean read) {
        this.id = id;
        this.groupId = groupId;
        this.groupName = groupName == null ? "" : groupName;
        this.senderId = senderId;
        this.recipientId = recipientId;
        this.amountCents = amountCents;
        this.message = message == null ? "" : message.trim();
        this.createdAt = createdAt;
        this.read = read;
    }

    public String getId() {
        return id;
    }

    public String getGroupId() {
        return groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getRecipientId() {
        return recipientId;
    }

    /** What the recipient owed the sender in this group when the reminder was sent. */
    public long getAmountCents() {
        return amountCents;
    }

    public String getMessage() {
        return message;
    }

    public boolean hasMessage() {
        return !message.isEmpty();
    }

    /** When the reminder was sent, in milliseconds since the epoch. */
    public long getCreatedAt() {
        return createdAt;
    }

    public boolean isRead() {
        return read;
    }

    public boolean isSentBy(String uid) {
        return uid != null && uid.equals(senderId);
    }

    public boolean isFor(String uid) {
        return uid != null && uid.equals(recipientId);
    }

    /** A copy with the read flag changed (the only field a recipient may update). */
    public Reminder withRead(boolean newRead) {
        return new Reminder(id, groupId, groupName, senderId, recipientId, amountCents, message,
                createdAt, newRead);
    }

    /** A copy with the id Firestore assigned when the reminder was saved. */
    public Reminder withId(String newId) {
        return new Reminder(newId, groupId, groupName, senderId, recipientId, amountCents,
                message, createdAt, read);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Reminder)) return false;
        Reminder other = (Reminder) o;
        return amountCents == other.amountCents
                && createdAt == other.createdAt
                && read == other.read
                && Objects.equals(id, other.id)
                && Objects.equals(groupId, other.groupId)
                && groupName.equals(other.groupName)
                && Objects.equals(senderId, other.senderId)
                && Objects.equals(recipientId, other.recipientId)
                && message.equals(other.message);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, groupId, groupName, senderId, recipientId, amountCents, message,
                createdAt, read);
    }

    @Override
    public String toString() {
        return "Reminder{" + senderId + " -> " + recipientId + ", " + amountCents + " cents, "
                + groupName + (read ? ", read" : ", unread") + "}";
    }
}
