package com.team04.splitsmart.data;

import com.team04.splitsmart.model.Expense;
import com.team04.splitsmart.model.Group;
import com.team04.splitsmart.model.Receipt;
import com.team04.splitsmart.model.Reminder;
import com.team04.splitsmart.model.Transaction;
import com.team04.splitsmart.model.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory stand-ins for the Firebase repositories, so ViewModels can be tested on the JVM.
 * Every call answers immediately on the calling thread, like a Firestore cache hit. They live
 * in the {@code data} package because {@link Subscription}'s constructor is package-private.
 */
public final class FakeRepositories {
    private FakeRepositories() {
    }

    /** A registration that only records that it was removed. */
    public static final class FakeRegistration {
        public boolean removed;

        Subscription subscription() {
            return new Subscription(() -> removed = true);
        }
    }

    public static class FakeAuth extends AuthRepository {
        private final String uid;

        public FakeAuth(String uid) {
            super(null, null);
            this.uid = uid;
        }

        @Override
        public String getCurrentUserId() {
            return uid;
        }

        @Override
        public boolean isLoggedIn() {
            return uid != null;
        }
    }

    public static class FakeUsers extends UserRepository {
        private final Map<String, User> users = new HashMap<>();

        public FakeUsers(User... list) {
            super(null);
            for (User user : list) {
                users.put(user.getUid(), user);
            }
        }

        @Override
        public void getUser(String uid, DataCallback<User> callback) {
            User user = users.get(uid);
            if (user == null) {
                callback.onFailure(new RepositoryException("This user no longer exists.", true,
                        null));
            } else {
                callback.onSuccess(user);
            }
        }

        @Override
        public void getUsers(List<String> uids, DataCallback<List<User>> callback) {
            List<User> result = new ArrayList<>();
            for (String uid : uids) {
                User user = users.get(uid);
                result.add(user != null ? user : new User(uid, "Unknown user", "", ""));
            }
            callback.onSuccess(result);
        }
    }

    public static class FakeGroups extends GroupRepository {
        private final Map<String, Group> groups = new HashMap<>();
        public final FakeRegistration groupsListener = new FakeRegistration();

        public FakeGroups(Group... list) {
            super(null);
            for (Group group : list) {
                groups.put(group.getId(), group);
            }
        }

        @Override
        public void getGroup(String groupId, DataCallback<Group> callback) {
            Group group = groups.get(groupId);
            if (group == null) {
                callback.onFailure(new RepositoryException("This group no longer exists.", true,
                        null));
            } else {
                callback.onSuccess(group);
            }
        }

        @Override
        public void getGroupsForUser(String uid, DataCallback<List<Group>> callback) {
            List<Group> result = new ArrayList<>();
            for (Group group : groups.values()) {
                if (group.isMember(uid)) {
                    result.add(group);
                }
            }
            callback.onSuccess(result);
        }

        @Override
        public Subscription observeGroupsForUser(String uid, Runnable onChange) {
            return groupsListener.subscription();
        }

        @Override
        public Subscription observeGroup(String groupId, Runnable onChange) {
            return new FakeRegistration().subscription();
        }
    }

    public static class FakeTransactions extends TransactionRepository {
        private final Map<String, List<Transaction>> byGroup = new HashMap<>();
        public int adds;
        public int updates;
        private int nextId = 1;

        public FakeTransactions() {
            super(null);
        }

        public Transaction find(String groupId, String id) {
            List<Transaction> list = byGroup.get(groupId);
            if (list != null) {
                for (Transaction transaction : list) {
                    if (transaction.getId().equals(id)) {
                        return transaction;
                    }
                }
            }
            return null;
        }

        @Override
        public void getTransaction(String groupId, String transactionId,
                                   DataCallback<Transaction> callback) {
            Transaction found = find(groupId, transactionId);
            if (found == null) {
                callback.onFailure(new RepositoryException(
                        "This transaction no longer exists.", true, null));
            } else {
                callback.onSuccess(found);
            }
        }

        @Override
        public void addExpense(Expense expense, long nowMillis, DataCallback<String> callback) {
            adds++;
            String id = "new-expense-" + nextId++;
            byGroup.computeIfAbsent(expense.getGroupId(), key -> new ArrayList<>())
                    .add(copyWithId(expense, id));
            callback.onSuccess(id);
        }

        @Override
        public void updateExpense(Expense expense, long nowMillis, DataCallback<Void> callback) {
            updates++;
            List<Transaction> list = byGroup.computeIfAbsent(expense.getGroupId(),
                    key -> new ArrayList<>());
            list.removeIf(existing -> existing.getId().equals(expense.getId()));
            list.add(expense);
            callback.onSuccess(null);
        }

        private static Expense copyWithId(Expense e, String id) {
            return new Expense(id, e.getGroupId(), e.getCreatorId(), e.getDate(),
                    e.getCreatedAt(), e.getNote(), e.getTitle(), e.getTotalCents(),
                    e.getCategory(), e.getPayerId(), e.getSplitMethod(), e.getShares());
        }

        public FakeTransactions with(String groupId, List<? extends Transaction> transactions) {
            byGroup.put(groupId, new ArrayList<>(transactions));
            return this;
        }

        @Override
        public void getTransactions(String groupId, DataCallback<List<Transaction>> callback) {
            List<Transaction> list = byGroup.get(groupId);
            callback.onSuccess(list == null ? new ArrayList<>() : new ArrayList<>(list));
        }

        @Override
        public Subscription observeTransactions(String groupId, Runnable onChange) {
            return new FakeRegistration().subscription();
        }
    }

    /** Stores receipt photos in a list; {@link #failNextWrite} simulates an upload error. */
    public static class FakeReceipts extends ReceiptRepository {
        public final List<Receipt> stored = new ArrayList<>();
        public final List<String> deletedIds = new ArrayList<>();
        public boolean failNextWrite;
        private int nextId = 1;

        public FakeReceipts(Receipt... initial) {
            super(null);
            for (Receipt receipt : initial) {
                stored.add(receipt);
            }
        }

        public List<Receipt> forExpense(String transactionId) {
            List<Receipt> result = new ArrayList<>();
            for (Receipt receipt : stored) {
                if (transactionId.equals(receipt.getTransactionId())) {
                    result.add(receipt);
                }
            }
            result.sort((a, b) -> Long.compare(a.getCreatedAt(), b.getCreatedAt()));
            return result;
        }

        @Override
        public void getReceipts(String groupId, String transactionId,
                                DataCallback<List<Receipt>> callback) {
            callback.onSuccess(forExpense(transactionId));
        }

        @Override
        public void getReceipt(String groupId, String receiptId, DataCallback<Receipt> callback) {
            for (Receipt receipt : stored) {
                if (receiptId.equals(receipt.getId())) {
                    callback.onSuccess(receipt);
                    return;
                }
            }
            callback.onFailure(new RepositoryException("This receipt no longer exists.", true,
                    null));
        }

        @Override
        public void addReceipt(Receipt receipt, DataCallback<Receipt> callback) {
            if (failNextWrite) {
                failNextWrite = false;
                callback.onFailure(new RepositoryException("You're offline."));
                return;
            }
            Receipt saved = receipt.savedAs("receipt-" + nextId++, receipt.getTransactionId());
            stored.add(saved);
            callback.onSuccess(saved);
        }

        @Override
        public void deleteReceipt(String groupId, String receiptId, DataCallback<Void> callback) {
            if (failNextWrite) {
                failNextWrite = false;
                callback.onFailure(new RepositoryException("You're offline."));
                return;
            }
            stored.removeIf(receipt -> receiptId.equals(receipt.getId()));
            deletedIds.add(receiptId);
            callback.onSuccess(null);
        }
    }

    /**
     * Stores reminders in a list and calls the inbox listener after every change, like a
     * Firestore snapshot listener. {@link #deliver} simulates a reminder sent from another phone.
     */
    public static class FakeReminders extends ReminderRepository {
        public final List<Reminder> stored = new ArrayList<>();
        public final FakeRegistration inboxListener = new FakeRegistration();
        /** When true, the next write fails like a Firestore permission error. */
        public boolean failNextWrite;
        private DataCallback<List<Reminder>> listener;
        private String listeningFor;
        private int nextId = 1;

        public FakeReminders(Reminder... initial) {
            super(null);
            for (Reminder reminder : initial) {
                stored.add(reminder);
            }
        }

        public void deliver(Reminder reminder) {
            stored.add(reminder);
            notifyListener();
        }

        public Reminder find(String id) {
            for (Reminder reminder : stored) {
                if (id.equals(reminder.getId())) {
                    return reminder;
                }
            }
            return null;
        }

        private boolean failIfAsked(DataCallback<?> callback) {
            if (failNextWrite) {
                failNextWrite = false;
                callback.onFailure(new RepositoryException("You don't have permission to do that."));
                return true;
            }
            return false;
        }

        private void notifyListener() {
            if (listener == null || inboxListener.removed) {
                return;
            }
            List<Reminder> received = new ArrayList<>();
            for (Reminder reminder : stored) {
                if (reminder.isFor(listeningFor)) {
                    received.add(reminder);
                }
            }
            listener.onSuccess(received);
        }

        @Override
        public void sendReminder(Reminder reminder, DataCallback<Reminder> callback) {
            if (failIfAsked(callback)) {
                return;
            }
            Reminder saved = reminder.withId("r" + nextId++);
            stored.add(saved);
            notifyListener();
            callback.onSuccess(saved);
        }

        @Override
        public void getSentReminders(String senderId, DataCallback<List<Reminder>> callback) {
            List<Reminder> sent = new ArrayList<>();
            for (Reminder reminder : stored) {
                if (reminder.isSentBy(senderId)) {
                    sent.add(reminder);
                }
            }
            callback.onSuccess(sent);
        }

        @Override
        public Subscription observeReceivedReminders(String recipientId,
                                                     DataCallback<List<Reminder>> callback) {
            listener = callback;
            listeningFor = recipientId;
            notifyListener();
            return inboxListener.subscription();
        }

        @Override
        public void setRead(String reminderId, boolean read, DataCallback<Void> callback) {
            if (failIfAsked(callback)) {
                return;
            }
            for (int i = 0; i < stored.size(); i++) {
                if (reminderId.equals(stored.get(i).getId())) {
                    stored.set(i, stored.get(i).withRead(read));
                }
            }
            notifyListener();
            callback.onSuccess(null);
        }

        @Override
        public void markAllRead(List<String> reminderIds, DataCallback<Void> callback) {
            if (failIfAsked(callback)) {
                return;
            }
            for (int i = 0; i < stored.size(); i++) {
                if (reminderIds.contains(stored.get(i).getId())) {
                    stored.set(i, stored.get(i).withRead(true));
                }
            }
            notifyListener();
            callback.onSuccess(null);
        }

        @Override
        public void deleteReminder(String reminderId, DataCallback<Void> callback) {
            if (failIfAsked(callback)) {
                return;
            }
            stored.removeIf(reminder -> reminderId.equals(reminder.getId()));
            notifyListener();
            callback.onSuccess(null);
        }
    }
}
