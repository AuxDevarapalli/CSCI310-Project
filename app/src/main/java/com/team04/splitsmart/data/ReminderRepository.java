package com.team04.splitsmart.data;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.team04.splitsmart.model.Reminder;

import java.util.ArrayList;
import java.util.List;

/**
 * Stores in-app payment reminders in {@code reminders/{reminderId}} (Project 2.5). A reminder is
 * readable only by its sender and its recipient (see {@code firestore.rules}), so every query
 * filters on one of those two fields. Sorting happens in the app, so no composite index is
 * needed.
 */
public class ReminderRepository {
    /** Firestore allows at most 500 writes in one batch. */
    private static final int MAX_BATCH_WRITES = 450;

    private final FirebaseFirestore db;

    public ReminderRepository(FirebaseFirestore db) {
        this.db = db;
    }

    public static ReminderRepository create() {
        return new ReminderRepository(FirebaseFirestore.getInstance());
    }

    private CollectionReference reminders() {
        return db.collection(FirestoreMapper.REMINDERS);
    }

    /** Sends a reminder and returns it with the id Firestore assigned. */
    public void sendReminder(Reminder reminder, DataCallback<Reminder> callback) {
        DocumentReference ref = reminders().document();
        ref.set(FirestoreMapper.reminderToMap(reminder))
                .addOnSuccessListener(ignored -> callback.onSuccess(reminder.withId(ref.getId())))
                .addOnFailureListener(e -> callback.onFailure(FirebaseErrors.wrap(e)));
    }

    /** Every reminder the user has sent, in no particular order (for "Reminded ..." notes). */
    public void getSentReminders(String senderId, DataCallback<List<Reminder>> callback) {
        reminders().whereEqualTo(FirestoreMapper.SENDER_ID, senderId).get()
                .addOnSuccessListener(query -> callback.onSuccess(toReminders(query)))
                .addOnFailureListener(e -> callback.onFailure(FirebaseErrors.wrap(e)));
    }

    /**
     * Delivers the user's received reminders now and again every time one arrives, is marked
     * read or unread, or is deleted, on any phone. Errors (for example losing the connection
     * permanently) are passed to {@code onFailure}; the listener keeps running until removed.
     */
    public Subscription observeReceivedReminders(String recipientId,
                                                 DataCallback<List<Reminder>> listener) {
        return new Subscription(reminders()
                .whereEqualTo(FirestoreMapper.RECIPIENT_ID, recipientId)
                .addSnapshotListener((query, error) -> {
                    if (error != null) {
                        listener.onFailure(FirebaseErrors.wrap(error));
                    } else if (query != null) {
                        listener.onSuccess(toReminders(query));
                    }
                }));
    }

    /** The recipient marks one reminder as read or unread (the only change the rules allow). */
    public void setRead(String reminderId, boolean read, DataCallback<Void> callback) {
        reminders().document(reminderId).update(FirestoreMapper.READ, read)
                .addOnSuccessListener(ignored -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onFailure(FirebaseErrors.wrap(e)));
    }

    /** Marks several reminders as read in as few batches as possible. */
    public void markAllRead(List<String> reminderIds, DataCallback<Void> callback) {
        if (reminderIds == null || reminderIds.isEmpty()) {
            callback.onSuccess(null);
            return;
        }
        commitReadBatches(new ArrayList<>(reminderIds), 0, callback);
    }

    private void commitReadBatches(List<String> ids, int start, DataCallback<Void> callback) {
        int end = Math.min(start + MAX_BATCH_WRITES, ids.size());
        WriteBatch batch = db.batch();
        for (int i = start; i < end; i++) {
            batch.update(reminders().document(ids.get(i)), FirestoreMapper.READ, true);
        }
        batch.commit()
                .addOnSuccessListener(ignored -> {
                    if (end < ids.size()) {
                        commitReadBatches(ids, end, callback);
                    } else {
                        callback.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(FirebaseErrors.wrap(e)));
    }

    /** The sender or the recipient removes a reminder. */
    public void deleteReminder(String reminderId, DataCallback<Void> callback) {
        reminders().document(reminderId).delete()
                .addOnSuccessListener(ignored -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onFailure(FirebaseErrors.wrap(e)));
    }

    private static List<Reminder> toReminders(QuerySnapshot query) {
        List<Reminder> result = new ArrayList<>();
        for (DocumentSnapshot snapshot : query.getDocuments()) {
            result.add(FirestoreMapper.toReminder(snapshot));
        }
        return result;
    }
}
