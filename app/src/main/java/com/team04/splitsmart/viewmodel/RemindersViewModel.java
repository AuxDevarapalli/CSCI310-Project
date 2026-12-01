package com.team04.splitsmart.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.team04.splitsmart.data.AuthRepository;
import com.team04.splitsmart.data.DataCallback;
import com.team04.splitsmart.data.ReminderRepository;
import com.team04.splitsmart.data.Subscription;
import com.team04.splitsmart.data.UserRepository;
import com.team04.splitsmart.logic.reminder.ReminderInbox;
import com.team04.splitsmart.model.Reminder;
import com.team04.splitsmart.model.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The reminders inbox (Project 2.5): every payment reminder the user has received, newest
 * first, with the sender, amount and group. The list updates live while the screen is open, and
 * the user can mark reminders read or unread, mark all as read, or delete them.
 */
public class RemindersViewModel extends BaseViewModel {
    private final AuthRepository authRepository;
    private final UserRepository userRepository;
    private final ReminderRepository reminderRepository;

    private final Map<String, User> senders = new HashMap<>();
    private List<Reminder> received = new ArrayList<>();
    private boolean unreadOnly;
    private Subscription subscription;

    private final MutableLiveData<List<ReminderItem>> items = new MutableLiveData<>();
    private final MutableLiveData<Integer> unreadCount = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> totalCount = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> showingUnreadOnly = new MutableLiveData<>(false);
    private final MutableLiveData<String> loadError = new MutableLiveData<>();

    public RemindersViewModel(AuthRepository authRepository, UserRepository userRepository,
                              ReminderRepository reminderRepository) {
        this.authRepository = authRepository;
        this.userRepository = userRepository;
        this.reminderRepository = reminderRepository;
    }

    /** The rows to show, newest first, after the All / Unread filter. */
    public LiveData<List<ReminderItem>> getItems() {
        return items;
    }

    public LiveData<Integer> getUnreadCount() {
        return unreadCount;
    }

    /** Every received reminder, before filtering (to tell "none at all" from "none unread"). */
    public LiveData<Integer> getTotalCount() {
        return totalCount;
    }

    public LiveData<Boolean> getShowingUnreadOnly() {
        return showingUnreadOnly;
    }

    /** Non-null when the reminders could not be loaded. */
    public LiveData<String> getLoadError() {
        return loadError;
    }

    public String getCurrentUserId() {
        return authRepository.getCurrentUserId();
    }

    /** Starts listening for the user's reminders; calling it again does nothing. */
    public void start() {
        String uid = authRepository.getCurrentUserId();
        if (subscription != null || uid == null) {
            return;
        }
        loading.setValue(true);
        subscription = reminderRepository.observeReceivedReminders(uid,
                new DataCallback<List<Reminder>>() {
                    @Override
                    public void onSuccess(List<Reminder> reminders) {
                        loading.setValue(false);
                        loadError.setValue(null);
                        received = new ArrayList<>(reminders);
                        publish();
                        loadMissingSenders();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        loading.setValue(false);
                        loadError.setValue(e.getMessage());
                    }
                });
    }

    @Override
    protected void onCleared() {
        if (subscription != null) {
            subscription.remove();
            subscription = null;
        }
    }

    /** All reminders, or only the unread ones. */
    public void setUnreadOnly(boolean value) {
        if (unreadOnly == value) {
            return;
        }
        unreadOnly = value;
        showingUnreadOnly.setValue(value);
        publish();
    }

    /** Marks a read reminder as unread and an unread one as read. */
    public void toggleRead(Reminder reminder) {
        if (reminder == null || reminder.getId() == null) {
            return;
        }
        setRead(reminder, !reminder.isRead());
    }

    /** Opening a reminder's actions marks it read, like opening an email. */
    public void markRead(Reminder reminder) {
        if (reminder != null && reminder.getId() != null && !reminder.isRead()) {
            setRead(reminder, true);
        }
    }

    private void setRead(Reminder reminder, boolean read) {
        replaceLocally(reminder.withRead(read));
        reminderRepository.setRead(reminder.getId(), read, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void value) {
                // The live listener delivers the saved state.
            }

            @Override
            public void onFailure(Exception e) {
                replaceLocally(reminder);
                showError(e);
            }
        });
    }

    public void markAllRead() {
        List<String> ids = ReminderInbox.unreadIds(received);
        if (ids.isEmpty()) {
            showInfo("All reminders are already read");
            return;
        }
        List<Reminder> before = new ArrayList<>(received);
        List<Reminder> after = new ArrayList<>();
        for (Reminder reminder : received) {
            after.add(reminder.withRead(true));
        }
        received = after;
        publish();
        reminderRepository.markAllRead(ids, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void value) {
                showInfo(ids.size() == 1
                        ? "Marked 1 reminder as read"
                        : "Marked " + ids.size() + " reminders as read");
            }

            @Override
            public void onFailure(Exception e) {
                received = before;
                publish();
                showError(e);
            }
        });
    }

    /** Removes a reminder from the inbox after the screen has asked for confirmation. */
    public void delete(Reminder reminder) {
        if (reminder == null || reminder.getId() == null) {
            return;
        }
        List<Reminder> before = new ArrayList<>(received);
        List<Reminder> after = new ArrayList<>();
        for (Reminder existing : received) {
            if (!reminder.getId().equals(existing.getId())) {
                after.add(existing);
            }
        }
        received = after;
        publish();
        reminderRepository.deleteReminder(reminder.getId(), new DataCallback<Void>() {
            @Override
            public void onSuccess(Void value) {
                showInfo("Reminder deleted");
            }

            @Override
            public void onFailure(Exception e) {
                received = before;
                publish();
                showError(e);
            }
        });
    }

    /** Shows a change right away; the live listener later confirms it. */
    private void replaceLocally(Reminder updated) {
        List<Reminder> copy = new ArrayList<>(received);
        for (int i = 0; i < copy.size(); i++) {
            if (updated.getId().equals(copy.get(i).getId())) {
                copy.set(i, updated);
            }
        }
        received = copy;
        publish();
    }

    /** Loads the names of senders not seen before, then redraws the list. */
    private void loadMissingSenders() {
        List<String> missing = new ArrayList<>();
        for (String uid : ReminderInbox.senderIds(received)) {
            if (!senders.containsKey(uid)) {
                missing.add(uid);
            }
        }
        if (missing.isEmpty()) {
            return;
        }
        userRepository.getUsers(missing, new DataCallback<List<User>>() {
            @Override
            public void onSuccess(List<User> users) {
                for (User user : users) {
                    senders.put(user.getUid(), user);
                }
                publish();
            }

            @Override
            public void onFailure(Exception e) {
                // Rows keep the placeholder name; everything else still works.
            }
        });
    }

    private void publish() {
        List<ReminderItem> rows = new ArrayList<>();
        for (Reminder reminder : ReminderInbox.filter(received, unreadOnly)) {
            rows.add(new ReminderItem(reminder, senders.get(reminder.getSenderId())));
        }
        // Counts first, so a screen redrawing on the new rows already sees the new counts.
        totalCount.setValue(received.size());
        unreadCount.setValue(ReminderInbox.unreadCount(received));
        items.setValue(rows);
    }
}
