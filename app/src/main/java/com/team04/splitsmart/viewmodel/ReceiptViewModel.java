package com.team04.splitsmart.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.team04.splitsmart.data.AuthRepository;
import com.team04.splitsmart.data.DataCallback;
import com.team04.splitsmart.data.GroupRepository;
import com.team04.splitsmart.data.ReceiptRepository;
import com.team04.splitsmart.data.TransactionRepository;
import com.team04.splitsmart.data.UserRepository;
import com.team04.splitsmart.model.Group;
import com.team04.splitsmart.model.Receipt;
import com.team04.splitsmart.model.Transaction;
import com.team04.splitsmart.model.User;

/**
 * The full-screen receipt viewer (Project 2.5): one receipt photo, who attached it, and a
 * delete action for its uploader, the expense's creator or the group owner.
 */
public class ReceiptViewModel extends BaseViewModel {
    private final AuthRepository authRepository;
    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final ReceiptRepository receiptRepository;

    private final MutableLiveData<Receipt> receipt = new MutableLiveData<>();
    private final MutableLiveData<String> uploaderName = new MutableLiveData<>();
    private final MutableLiveData<Boolean> canDelete = new MutableLiveData<>(false);
    private final MutableLiveData<String> loadError = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> deleted = new MutableLiveData<>();
    private boolean started;

    public ReceiptViewModel(AuthRepository authRepository, GroupRepository groupRepository,
                            UserRepository userRepository,
                            TransactionRepository transactionRepository,
                            ReceiptRepository receiptRepository) {
        this.authRepository = authRepository;
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.receiptRepository = receiptRepository;
    }

    public LiveData<Receipt> getReceipt() {
        return receipt;
    }

    /** "You" or the name of the member who attached the receipt. */
    public LiveData<String> getUploaderName() {
        return uploaderName;
    }

    public LiveData<Boolean> getCanDelete() {
        return canDelete;
    }

    public LiveData<String> getLoadError() {
        return loadError;
    }

    public LiveData<Event<Boolean>> getDeleted() {
        return deleted;
    }

    /** Loads the receipt once; members of the group only (enforced by the rules too). */
    public void load(String groupId, String receiptId) {
        if (started) {
            return;
        }
        started = true;
        loading.setValue(true);
        groupRepository.getGroup(groupId, new DataCallback<Group>() {
            @Override
            public void onSuccess(Group group) {
                String me = authRepository.getCurrentUserId();
                if (!group.isMember(me)) {
                    fail("You are not a member of this group.");
                    return;
                }
                loadReceipt(group, receiptId);
            }

            @Override
            public void onFailure(Exception e) {
                fail(e.getMessage());
            }
        });
    }

    private void loadReceipt(Group group, String receiptId) {
        receiptRepository.getReceipt(group.getId(), receiptId, new DataCallback<Receipt>() {
            @Override
            public void onSuccess(Receipt loaded) {
                loading.setValue(false);
                loadError.setValue(null);
                receipt.setValue(loaded);
                String me = authRepository.getCurrentUserId();
                canDelete.setValue(loaded.isUploadedBy(me) || group.isOwner(me));
                loadUploader(loaded, me);
                checkExpenseCreator(group, loaded, me);
            }

            @Override
            public void onFailure(Exception e) {
                fail(e.getMessage());
            }
        });
    }

    private void loadUploader(Receipt loaded, String me) {
        if (loaded.isUploadedBy(me)) {
            uploaderName.setValue("You");
            return;
        }
        userRepository.getUser(loaded.getUploaderId(), new DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                uploaderName.setValue(user.getName());
            }

            @Override
            public void onFailure(Exception e) {
                uploaderName.setValue("A group member");
            }
        });
    }

    /** The expense's creator may also delete its receipts. */
    private void checkExpenseCreator(Group group, Receipt loaded, String me) {
        if (Boolean.TRUE.equals(canDelete.getValue()) || loaded.getTransactionId() == null) {
            return;
        }
        transactionRepository.getTransaction(group.getId(), loaded.getTransactionId(),
                new DataCallback<Transaction>() {
                    @Override
                    public void onSuccess(Transaction expense) {
                        if (expense.isCreatedBy(me)) {
                            canDelete.setValue(true);
                        }
                    }

                    @Override
                    public void onFailure(Exception e) {
                        // Viewing still works; only the delete action stays hidden.
                    }
                });
    }

    /** Deletes the receipt after the screen has asked for confirmation. */
    public void delete() {
        Receipt current = receipt.getValue();
        if (current == null || isLoading() || !Boolean.TRUE.equals(canDelete.getValue())) {
            return;
        }
        loading.setValue(true);
        receiptRepository.deleteReceipt(current.getGroupId(), current.getId(),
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

    private void fail(String message) {
        loading.setValue(false);
        loadError.setValue(message == null ? "Could not load this receipt." : message);
    }
}
