package com.team04.splitsmart.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.team04.splitsmart.data.AuthRepository;
import com.team04.splitsmart.data.DataCallback;
import com.team04.splitsmart.data.GroupRepository;
import com.team04.splitsmart.data.ReminderRepository;
import com.team04.splitsmart.data.TransactionRepository;
import com.team04.splitsmart.data.UserRepository;
import com.team04.splitsmart.logic.balance.BalanceCalculator;
import com.team04.splitsmart.logic.balance.BalanceSummary;
import com.team04.splitsmart.logic.balance.PairBalance;
import com.team04.splitsmart.logic.reminder.ReminderInbox;
import com.team04.splitsmart.logic.validation.DateProvider;
import com.team04.splitsmart.logic.validation.InputValidator;
import com.team04.splitsmart.logic.validation.ValidationResult;
import com.team04.splitsmart.model.Group;
import com.team04.splitsmart.model.Reminder;
import com.team04.splitsmart.model.Transaction;
import com.team04.splitsmart.model.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The group balance page (FR 4.1 to FR 4.5, design Figure 5). Balances are recomputed from
 * every expense and settlement each time the page loads, so they always match the history.
 * Project 2.5: from this page the user can also send an in-app payment reminder to any member
 * who owes them money, and sees when they last reminded each member.
 */
public class BalanceViewModel extends BaseViewModel {
    private final AuthRepository authRepository;
    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final ReminderRepository reminderRepository;
    private final BalanceCalculator calculator;
    private final InputValidator validator;
    private final DateProvider dateProvider;

    private final MutableLiveData<BalanceSummary> summary = new MutableLiveData<>();
    private final MutableLiveData<Group> group = new MutableLiveData<>();
    private final MutableLiveData<String> loadError = new MutableLiveData<>();
    private final MutableLiveData<Map<String, Long>> lastReminded =
            new MutableLiveData<>(Collections.emptyMap());
    private final MutableLiveData<Event<String>> reminderSent = new MutableLiveData<>();
    private boolean sendingReminder;

    public BalanceViewModel(AuthRepository authRepository, GroupRepository groupRepository,
                            UserRepository userRepository,
                            TransactionRepository transactionRepository,
                            ReminderRepository reminderRepository, BalanceCalculator calculator,
                            InputValidator validator, DateProvider dateProvider) {
        this.authRepository = authRepository;
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.reminderRepository = reminderRepository;
        this.calculator = calculator;
        this.validator = validator;
        this.dateProvider = dateProvider;
    }

    public LiveData<BalanceSummary> getSummary() {
        return summary;
    }

    public LiveData<Group> getGroup() {
        return group;
    }

    /** Non-null when loading failed; the page shows it with a Retry button. */
    public LiveData<String> getLoadError() {
        return loadError;
    }

    public String getCurrentUserId() {
        return authRepository.getCurrentUserId();
    }

    /** Member id -> when the current user last reminded them in this group (milliseconds). */
    public LiveData<Map<String, Long>> getLastReminded() {
        return lastReminded;
    }

    /** One-time event carrying the name of the member who was just reminded. */
    public LiveData<Event<String>> getReminderSent() {
        return reminderSent;
    }

    public void loadBalances(String groupId) {
        loading.setValue(true);
        groupRepository.getGroup(groupId, new DataCallback<Group>() {
            @Override
            public void onSuccess(Group loaded) {
                group.setValue(loaded);
                loadTransactions(loaded);
            }

            @Override
            public void onFailure(Exception e) {
                fail(e);
            }
        });
    }

    private void loadTransactions(Group loaded) {
        transactionRepository.getTransactions(loaded.getId(),
                new DataCallback<List<Transaction>>() {
                    @Override
                    public void onSuccess(List<Transaction> transactions) {
                        loadMembers(loaded, transactions);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        fail(e);
                    }
                });
    }

    private void loadMembers(Group loaded, List<Transaction> transactions) {
        userRepository.getUsers(loaded.getMemberIds(), new DataCallback<List<User>>() {
            @Override
            public void onSuccess(List<User> members) {
                BalanceSummary computed =
                        calculator.computeSummary(getCurrentUserId(), members, transactions);
                loading.setValue(false);
                loadError.setValue(null);
                summary.setValue(sorted(computed));
                loadLastReminded(loaded.getId());
            }

            @Override
            public void onFailure(Exception e) {
                fail(e);
            }
        });
    }

    /** Looks up when the user last reminded each member; failures only hide those notes. */
    private void loadLastReminded(String groupId) {
        String me = getCurrentUserId();
        if (me == null) {
            return;
        }
        reminderRepository.getSentReminders(me, new DataCallback<List<Reminder>>() {
            @Override
            public void onSuccess(List<Reminder> sent) {
                lastReminded.setValue(ReminderInbox.lastSentByRecipient(sent, me, groupId));
            }

            @Override
            public void onFailure(Exception e) {
                // Not essential: the balances are already on screen.
            }
        });
    }

    /**
     * Project 2.5: sends an in-app reminder to a member who currently owes the user money. The
     * amount is the debt shown on this page, and {@code message} is an optional note.
     */
    public void sendReminder(String recipientId, String message) {
        BalanceSummary current = summary.getValue();
        Group currentGroup = group.getValue();
        String me = getCurrentUserId();
        if (current == null || currentGroup == null || me == null || sendingReminder) {
            return;
        }
        PairBalance pair = findPair(current, recipientId);
        long owed = pair != null && pair.owesCurrentUser() ? pair.getAbsoluteCents() : 0;
        ValidationResult check = validator.validateReminder(me, recipientId, owed, message);
        if (!check.isValid()) {
            showError(check.getErrorMessage());
            return;
        }
        String name = pair.getOtherUser().getName();
        Reminder reminder = new Reminder(null, currentGroup.getId(), currentGroup.getName(), me,
                recipientId, owed, message, dateProvider.nowMillis(), false);
        sendingReminder = true;
        reminderRepository.sendReminder(reminder, new DataCallback<Reminder>() {
            @Override
            public void onSuccess(Reminder saved) {
                sendingReminder = false;
                Map<String, Long> updated = new HashMap<>(lastReminded.getValue() == null
                        ? Collections.emptyMap() : lastReminded.getValue());
                updated.put(recipientId, saved.getCreatedAt());
                lastReminded.setValue(updated);
                reminderSent.setValue(new Event<>(name));
            }

            @Override
            public void onFailure(Exception e) {
                sendingReminder = false;
                showError(e);
            }
        });
    }

    private static PairBalance findPair(BalanceSummary summary, String otherUserId) {
        if (otherUserId == null) {
            return null;
        }
        for (PairBalance pair : summary.getPairs()) {
            if (otherUserId.equals(pair.getOtherUserId())) {
                return pair;
            }
        }
        return null;
    }

    /** Open balances first (largest first), then members the user is settled up with. */
    private static BalanceSummary sorted(BalanceSummary summary) {
        List<PairBalance> pairs = new ArrayList<>(summary.getPairs());
        pairs.sort((a, b) -> {
            if (a.isSettled() != b.isSettled()) {
                return a.isSettled() ? 1 : -1;
            }
            int byAmount = Long.compare(b.getAbsoluteCents(), a.getAbsoluteCents());
            if (byAmount != 0) {
                return byAmount;
            }
            return a.getOtherUser().getName().compareToIgnoreCase(b.getOtherUser().getName());
        });
        return new BalanceSummary(summary.getTotalToPayCents(),
                summary.getTotalToReceiveCents(), pairs);
    }

    private void fail(Exception e) {
        loading.setValue(false);
        loadError.setValue(e.getMessage());
    }
}
