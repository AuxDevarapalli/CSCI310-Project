package com.team04.splitsmart.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.team04.splitsmart.R;
import com.team04.splitsmart.logic.validation.Money;
import com.team04.splitsmart.model.Reminder;
import com.team04.splitsmart.viewmodel.ReminderItem;

/** Cards in the reminders inbox (Project 2.5). Unread reminders are bold and have a dot. */
public class ReminderAdapter extends ListAdapter<ReminderItem, ReminderAdapter.Holder> {

    /** What the user can do with one reminder. */
    public interface Actions {
        void onOpen(Reminder reminder);

        void onToggleRead(Reminder reminder);

        void onSettleUp(Reminder reminder);

        void onDelete(Reminder reminder);
    }

    private static final DiffUtil.ItemCallback<ReminderItem> DIFF =
            new DiffUtil.ItemCallback<ReminderItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull ReminderItem a, @NonNull ReminderItem b) {
                    String idA = a.getReminder().getId();
                    return idA != null && idA.equals(b.getReminder().getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull ReminderItem a,
                                                  @NonNull ReminderItem b) {
                    return a.equals(b);
                }
            };

    private final Actions actions;

    public ReminderAdapter(Actions actions) {
        super(DIFF);
        this.actions = actions;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reminder, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position));
    }

    class Holder extends RecyclerView.ViewHolder {
        private final TextView avatar;
        private final TextView title;
        private final View unreadDot;
        private final TextView amount;
        private final TextView group;
        private final TextView message;
        private final TextView time;
        private final MaterialButton toggleRead;
        private final View settle;
        private final View delete;

        Holder(View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.reminder_avatar);
            title = itemView.findViewById(R.id.reminder_title);
            unreadDot = itemView.findViewById(R.id.reminder_unread_dot);
            amount = itemView.findViewById(R.id.reminder_amount);
            group = itemView.findViewById(R.id.reminder_group);
            message = itemView.findViewById(R.id.reminder_message);
            time = itemView.findViewById(R.id.reminder_time);
            toggleRead = itemView.findViewById(R.id.reminder_toggle_read);
            settle = itemView.findViewById(R.id.reminder_settle);
            delete = itemView.findViewById(R.id.reminder_delete);
        }

        void bind(ReminderItem item) {
            Context context = itemView.getContext();
            Reminder reminder = item.getReminder();
            String sender = item.getSenderName();
            if (item.getSender() != null) {
                UiUtils.bindAvatar(avatar, item.getSender());
            } else {
                UiUtils.bindAvatar(avatar, "?", reminder.getSenderId());
            }
            title.setText(context.getString(R.string.reminder_title, sender));
            title.setTypeface(null, reminder.isRead() ? Typeface.NORMAL : Typeface.BOLD);
            UiUtils.setVisible(unreadDot, !reminder.isRead());
            amount.setText(context.getString(R.string.reminder_amount,
                    Money.format(reminder.getAmountCents())));
            group.setText(context.getString(R.string.reminder_group, reminder.getGroupName()));
            UiUtils.setVisible(message, reminder.hasMessage());
            message.setText(context.getString(R.string.reminder_message_quote,
                    reminder.getMessage()));
            time.setText(context.getString(R.string.reminder_time,
                    UiUtils.relativeTime(reminder.getCreatedAt()),
                    reminder.isRead()
                            ? context.getString(R.string.reminder_state_read)
                            : context.getString(R.string.reminder_state_unread)));
            toggleRead.setText(reminder.isRead()
                    ? R.string.action_mark_unread : R.string.action_mark_read);

            itemView.setOnClickListener(v -> actions.onOpen(reminder));
            toggleRead.setOnClickListener(v -> actions.onToggleRead(reminder));
            settle.setOnClickListener(v -> actions.onSettleUp(reminder));
            delete.setOnClickListener(v -> actions.onDelete(reminder));
        }
    }
}
