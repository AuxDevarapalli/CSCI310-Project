package com.team04.splitsmart.model;

import java.util.Arrays;
import java.util.Objects;

/**
 * A photo of a receipt attached to an expense (Project 2.5, receipt management). The image is
 * stored in the database itself as a compressed JPEG, linked to its expense by
 * {@link #getTransactionId()}, and every member of the group can view it.
 */
public class Receipt {
    /** Largest JPEG stored for one receipt; keeps each document well under Firestore's 1 MiB. */
    public static final int MAX_IMAGE_BYTES = 800_000;
    /** Most receipts one expense can have. */
    public static final int MAX_PER_EXPENSE = 5;

    private final String id;
    private final String groupId;
    private final String transactionId;
    private final String uploaderId;
    private final long createdAt;
    private final int width;
    private final int height;
    private final byte[] image;

    public Receipt(String id, String groupId, String transactionId, String uploaderId,
                   long createdAt, int width, int height, byte[] image) {
        this.id = id;
        this.groupId = groupId;
        this.transactionId = transactionId;
        this.uploaderId = uploaderId;
        this.createdAt = createdAt;
        this.width = width;
        this.height = height;
        this.image = image == null ? new byte[0] : image;
    }

    public String getId() {
        return id;
    }

    public String getGroupId() {
        return groupId;
    }

    /** The expense this receipt belongs to. */
    public String getTransactionId() {
        return transactionId;
    }

    public String getUploaderId() {
        return uploaderId;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /** The JPEG bytes. Not copied, for speed: callers must not modify the array. */
    public byte[] getImage() {
        return image;
    }

    public boolean hasImage() {
        return image.length > 0;
    }

    public boolean isUploadedBy(String uid) {
        return uid != null && uid.equals(uploaderId);
    }

    /** A copy saved under {@code newId}, attached to {@code expenseId}. */
    public Receipt savedAs(String newId, String expenseId) {
        return new Receipt(newId, groupId, expenseId, uploaderId, createdAt, width, height, image);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Receipt)) return false;
        Receipt other = (Receipt) o;
        return createdAt == other.createdAt
                && width == other.width
                && height == other.height
                && Objects.equals(id, other.id)
                && Objects.equals(groupId, other.groupId)
                && Objects.equals(transactionId, other.transactionId)
                && Objects.equals(uploaderId, other.uploaderId)
                && Arrays.equals(image, other.image);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, groupId, transactionId, uploaderId, createdAt, width, height,
                Arrays.hashCode(image));
    }

    @Override
    public String toString() {
        return "Receipt{" + id + " for " + transactionId + ", " + width + "x" + height + ", "
                + image.length + " bytes}";
    }
}
