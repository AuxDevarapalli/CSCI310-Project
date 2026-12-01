package com.team04.splitsmart.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.team04.splitsmart.data.AuthRepository;
import com.team04.splitsmart.data.DataCallback;
import com.team04.splitsmart.data.GroupRepository;
import com.team04.splitsmart.data.ReceiptRepository;
import com.team04.splitsmart.data.TransactionRepository;
import com.team04.splitsmart.data.UserRepository;
import com.team04.splitsmart.model.Expense;
import com.team04.splitsmart.model.Group;
import com.team04.splitsmart.model.Receipt;
import com.team04.splitsmart.model.Transaction;
import com.team04.splitsmart.model.User;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Complete information about one expense or settlement (FR 5.5). Any member can view it; only
 * its creator can edit or delete it (FR 2.7, FR 5.3). Project 2.5: an expense's receipt photos
 * are listed too, for every member.
 */
public class TransactionDetailViewModel extends BaseViewModel {
    private final AuthRepository authRepository;
    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final ReceiptRepository receiptRepository;

    private Group loadedGroup;
    private final MutableLiveData<List<Receipt>> receipts =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Transaction> transaction = new MutableLiveData<>();
    private final MutableLiveData<Map<String, User>> users = new MutableLiveData<>();
    private final MutableLiveData<String> loadError = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> deleted = new MutableLiveData<>();

    public TransactionDetailViewModel(AuthRepository authRepository,
                                      GroupRepository groupRepository,
                                      UserRepository userRepository,
                                      TransactionRepository transactionRepository,
                                      ReceiptRepository receiptRepository) {
        this.authRepository = authRepository;
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.receiptRepository = receiptRepository;
    }

    /** The expense's receipt photos, oldest first; empty for settlements (Project 2.5). */
    public LiveData<List<Receipt>> getReceipts() {
        return receipts;
    }

    /** The uploader, the expense's creator and the group owner may delete a receipt. */
    public boolean canDeleteReceipt(Receipt receipt) {
        String me = getCurrentUserId();
        Transaction current = transaction.getValue();
        return receipt != null && me != null
                && (receipt.isUploadedBy(me)
                || (current != null && current.isCreatedBy(me))
                || (loadedGroup != null && loadedGroup.isOwner(me)));
    }

    /** Deletes a receipt after the screen has asked for confirmation. */
    public void deleteReceipt(Receipt receipt) {
        if (receipt == null || !canDeleteReceipt(receipt)) {
            showError("Only the person who attached this receipt, the expense's creator or "
                    + "the group owner can delete it.");
            return;
        }
        receiptRepository.deleteReceipt(receipt.getGroupId(), receipt.getId(),
                new DataCallback<Void>() {
                    @Override
                    public void onSuccess(Void value) {
                        showInfo("Receipt deleted");
                        Transaction current = transaction.getValue();
                        if (current != null) {
                            loadReceipts(current);
                        }
                    }

                    @Override
                    public void onFailure(Exception e) {
                        showError(e);
                    }
                });
    }

    private void loadReceipts(Transaction loaded) {
        if (!(loaded instanceof Expense)) {
            receipts.setValue(Collections.emptyList());
            return;
        }
        receiptRepository.getReceipts(loaded.getGroupId(), loaded.getId(),
                new DataCallback<List<Receipt>>() {
                    @Override
                    public void onSuccess(List<Receipt> stored) {
                        receipts.setValue(stored);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        receipts.setValue(Collections.emptyList());
                    }
                });
    }

    public LiveData<Transaction> getTransaction() {
        return transaction;
    }

    /** Group members by uid, for showing names. */
    public LiveData<Map<String, User>> getUsers() {
        return users;
    }

    public LiveData<String> getLoadError() {
        return loadError;
    }

    public LiveData<Event<Boolean>> getDeleted() {
        return deleted;
    }

    public String getCurrentUserId() {
        return authRepository.getCurrentUserId();
    }

    /** Only the creator may edit or delete (FR 2.7, FR 5.3). */
    public boolean canEdit() {
        Transaction current = transaction.getValue();
        return current != null && current.isCreatedBy(getCurrentUserId());
    }

    /** Loads (or reloads, after an edit) the transaction and the group's members. */
    public void load(String groupId, String transactionId) {
        loading.setValue(true);
        groupRepository.getGroup(groupId, new DataCallback<Group>() {
            @Override
            public void onSuccess(Group group) {
                if (!group.isMember(getCurrentUserId())) {
                    fail("You are not a member of this group.");
                    return;
                }
                loadedGroup = group;
                loadUsers(group, transactionId);
            }

            @Override
            public void onFailure(Exception e) {
                fail(e.getMessage());
            }
        });
    }

    private void loadUsers(Group group, String transactionId) {
        userRepository.getUsers(group.getMemberIds(), new DataCallback<List<User>>() {
            @Override
            public void onSuccess(List<User> members) {
                Map<String, User> byId = new HashMap<>();
                for (User member : members) {
                    byId.put(member.getUid(), member);
                }
                users.setValue(byId);
                loadTransaction(group.getId(), transactionId);
            }

            @Override
            public void onFailure(Exception e) {
                fail(e.getMessage());
            }
        });
    }

    private void loadTransaction(String groupId, String transactionId) {
        transactionRepository.getTransaction(groupId, transactionId,
                new DataCallback<Transaction>() {
                    @Override
                    public void onSuccess(Transaction loaded) {
                        Map<String, User> known = users.getValue() == null
                                ? new HashMap<>() : new HashMap<>(users.getValue());
                        List<String> missing = FormerMembers.missingUserIds(
                                Collections.singletonList(loaded), known.keySet());
                        if (missing.isEmpty()) {
                            show(loaded);
                            return;
                        }
                        // Someone in this transaction has left the group: load their name too.
                        userRepository.getUsers(missing, new DataCallback<List<User>>() {
                            @Override
                            public void onSuccess(List<User> former) {
                                for (User user : former) {
                                    known.put(user.getUid(), user);
                                }
                                users.setValue(known);
                                show(loaded);
                            }

                            @Override
                            public void onFailure(Exception e) {
                                show(loaded);
                            }
                        });
                    }

                    @Override
                    public void onFailure(Exception e) {
                        fail(e.getMessage());
                    }
                });
    }

    private void show(Transaction loaded) {
        loading.setValue(false);
        loadError.setValue(null);
        transaction.setValue(loaded);
        loadReceipts(loaded);
    }

    private void fail(String message) {
        loading.setValue(false);
        loadError.setValue(message == null ? "Could not load this transaction." : message);
    }

    /** Deletes after the screen has asked for confirmation (FR 2.8, FR 5.3). */
    public void deleteTransaction() {
        Transaction current = transaction.getValue();
        if (current == null || isLoading()) {
            return;
        }
        if (!canEdit()) {
            showError("Only the person who created this "
                    + (current instanceof Expense ? "expense" : "settlement")
                    + " can delete it.");
            return;
        }
        loading.setValue(true);
        transactionRepository.deleteTransaction(current.getGroupId(), current.getId(),
                new DataCallback<Void>() {
                    @Override
                    public void onSuccess(Void value) {
                        loading.setValue(false);
                        deleted.setValue(new Event<>(true));
                    }

                    @Override
                    public void onFailure(Exception e) {
                        loading.setValue(false);
                        showError(e);
                    }
                });
    }
}
