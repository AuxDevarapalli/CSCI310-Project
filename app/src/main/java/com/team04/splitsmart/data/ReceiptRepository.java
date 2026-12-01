package com.team04.splitsmart.data;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.team04.splitsmart.model.Receipt;

import java.util.ArrayList;
import java.util.List;

/**
 * Stores receipt photos in {@code groups/{groupId}/receipts/{receiptId}} (Project 2.5). Each
 * receipt keeps the id of its expense, so an expense's receipts are one equality query, and
 * deleting an expense or a group can find and delete its receipts too (see
 * {@link TransactionRepository#deleteTransaction} and {@link GroupRepository#deleteGroup}).
 */
public class ReceiptRepository {
    private final FirebaseFirestore db;

    public ReceiptRepository(FirebaseFirestore db) {
        this.db = db;
    }

    public static ReceiptRepository create() {
        return new ReceiptRepository(FirebaseFirestore.getInstance());
    }

    static CollectionReference receipts(FirebaseFirestore db, String groupId) {
        return db.collection(FirestoreMapper.GROUPS).document(groupId)
                .collection(FirestoreMapper.RECEIPTS);
    }

    /** The receipts attached to one expense, oldest first. */
    public void getReceipts(String groupId, String transactionId,
                            DataCallback<List<Receipt>> callback) {
        receipts(db, groupId).whereEqualTo(FirestoreMapper.TRANSACTION_ID, transactionId).get()
                .addOnSuccessListener(query -> {
                    List<Receipt> result = new ArrayList<>();
                    for (DocumentSnapshot snapshot : query.getDocuments()) {
                        result.add(FirestoreMapper.toReceipt(snapshot, groupId));
                    }
                    // Sorted here instead of with orderBy() so no composite index is needed.
                    result.sort((a, b) -> Long.compare(a.getCreatedAt(), b.getCreatedAt()));
                    callback.onSuccess(result);
                })
                .addOnFailureListener(e -> callback.onFailure(FirebaseErrors.wrap(e)));
    }

    /** One receipt, for the full-screen viewer. Fails clearly if it was deleted. */
    public void getReceipt(String groupId, String receiptId, DataCallback<Receipt> callback) {
        receipts(db, groupId).document(receiptId).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        callback.onSuccess(FirestoreMapper.toReceipt(snapshot, groupId));
                    } else {
                        callback.onFailure(new RepositoryException(
                                "This receipt no longer exists.", true, null));
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(FirebaseErrors.wrap(e)));
    }

    /** Saves a new receipt and returns it with the id Firestore assigned. */
    public void addReceipt(Receipt receipt, DataCallback<Receipt> callback) {
        DocumentReference ref = receipts(db, receipt.getGroupId()).document();
        ref.set(FirestoreMapper.receiptToMap(receipt))
                .addOnSuccessListener(ignored -> callback.onSuccess(
                        receipt.savedAs(ref.getId(), receipt.getTransactionId())))
                .addOnFailureListener(e -> callback.onFailure(FirebaseErrors.wrap(e)));
    }

    /** Deletes one receipt (its uploader, the expense's creator or the group owner). */
    public void deleteReceipt(String groupId, String receiptId, DataCallback<Void> callback) {
        receipts(db, groupId).document(receiptId).delete()
                .addOnSuccessListener(ignored -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onFailure(FirebaseErrors.wrap(e)));
    }
}
