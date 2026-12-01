package com.team04.splitsmart.ui;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.team04.splitsmart.R;
import com.team04.splitsmart.model.Reminder;
import com.team04.splitsmart.viewmodel.ReminderItem;
import com.team04.splitsmart.viewmodel.RemindersViewModel;

import java.util.List;

/**
 * The payment reminders inbox (Project 2.5). Shows every reminder the user has received with
 * the sender, amount, group and message, newest first, and updates live. Each reminder can be
 * marked read or unread, used to settle up with the sender, or deleted.
 */
public class RemindersActivity extends BaseActivity {
    private RemindersViewModel viewModel;
    private ReminderAdapter adapter;
    private RecyclerView list;
    private View emptyView;
    private TextView emptyTitle;
    private TextView emptyMessage;
    private TextView errorView;
    private Chip unreadChip;
    private MenuItem markAllRead;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ensureSignedIn()) {
            return;
        }
        setContentWithInsets(R.layout.activity_reminders);
        viewModel = obtainViewModel(RemindersViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        markAllRead = toolbar.getMenu().findItem(R.id.action_mark_all_read);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_mark_all_read) {
                viewModel.markAllRead();
                return true;
            }
            return false;
        });

        list = findViewById(R.id.reminders_list);
        emptyView = findViewById(R.id.reminders_empty);
        emptyTitle = findViewById(R.id.reminders_empty_title);
        emptyMessage = findViewById(R.id.reminders_empty_message);
        errorView = findViewById(R.id.reminders_error);
        View progress = findViewById(R.id.reminders_progress);
        unreadChip = findViewById(R.id.reminders_filter_unread);
        ChipGroup filter = findViewById(R.id.reminders_filter);
        filter.setOnCheckedStateChangeListener((group, checkedIds) ->
                viewModel.setUnreadOnly(checkedIds.contains(R.id.reminders_filter_unread)));

        adapter = new ReminderAdapter(new ReminderAdapter.Actions() {
            @Override
            public void onOpen(Reminder reminder) {
                viewModel.markRead(reminder);
            }

            @Override
            public void onToggleRead(Reminder reminder) {
                viewModel.toggleRead(reminder);
            }

            @Override
            public void onSettleUp(Reminder reminder) {
                viewModel.markRead(reminder);
                startActivity(SettlementFormActivity.newCreateIntent(RemindersActivity.this,
                        reminder.getGroupId(), reminder.getSenderId()));
            }

            @Override
            public void onDelete(Reminder reminder) {
                new ConfirmDialog(RemindersActivity.this,
                        getString(R.string.confirm_delete_reminder_title),
                        getString(R.string.confirm_delete_reminder_message),
                        getString(R.string.action_delete),
                        () -> viewModel.delete(reminder)).show();
            }
        });
        list.setAdapter(adapter);

        viewModel.getItems().observe(this, this::render);
        viewModel.getUnreadCount().observe(this, count -> {
            int unread = count == null ? 0 : count;
            unreadChip.setText(unread > 0
                    ? getString(R.string.filter_reminders_unread_count, unread)
                    : getString(R.string.filter_reminders_unread));
            if (markAllRead != null) {
                markAllRead.setEnabled(unread > 0);
            }
        });
        viewModel.getLoading().observe(this,
                loading -> UiUtils.setVisible(progress, Boolean.TRUE.equals(loading)));
        viewModel.getLoadError().observe(this, error -> {
            UiUtils.setVisible(errorView, error != null);
            errorView.setText(error);
        });
        observeMessages(viewModel);
        viewModel.start();
    }

    private void render(List<ReminderItem> items) {
        UiUtils.submitKeepingTop(adapter, list, items);
        boolean empty = items == null || items.isEmpty();
        boolean unreadOnly = Boolean.TRUE.equals(viewModel.getShowingUnreadOnly().getValue());
        Integer total = viewModel.getTotalCount().getValue();
        UiUtils.setVisible(emptyView, empty);
        if (unreadOnly && total != null && total > 0) {
            emptyTitle.setText(R.string.empty_reminders_unread_title);
            emptyMessage.setText(R.string.empty_reminders_unread_message);
        } else {
            emptyTitle.setText(R.string.empty_reminders_title);
            emptyMessage.setText(R.string.empty_reminders_message);
        }
    }
}
