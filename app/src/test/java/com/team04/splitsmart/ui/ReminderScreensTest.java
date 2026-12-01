package com.team04.splitsmart.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ApplicationProvider;

import com.team04.splitsmart.R;
import com.team04.splitsmart.data.FakeRepositories.FakeAuth;
import com.team04.splitsmart.data.FakeRepositories.FakeGroups;
import com.team04.splitsmart.data.FakeRepositories.FakeReceipts;
import com.team04.splitsmart.data.FakeRepositories.FakeReminders;
import com.team04.splitsmart.data.FakeRepositories.FakeTransactions;
import com.team04.splitsmart.data.FakeRepositories.FakeUsers;
import com.team04.splitsmart.logic.validation.DateProvider;
import com.team04.splitsmart.model.Category;
import com.team04.splitsmart.model.Expense;
import com.team04.splitsmart.model.Group;
import com.team04.splitsmart.model.Reminder;
import com.team04.splitsmart.model.Share;
import com.team04.splitsmart.model.SplitMethod;
import com.team04.splitsmart.model.User;
import com.team04.splitsmart.viewmodel.AppContainer;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;

/**
 * Project 2.5: runs the real reminder screens (balance page, home screen, inbox) on the JVM
 * with in-memory repositories, clicks through them like a user, and saves a screenshot of each
 * step to {@code app/build/outputs/screens/} for review.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = TestSplitSmartApp.class, sdk = 35, qualifiers = "w393dp-h852dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReminderScreensTest {
    private static final String GROUP = "g1";

    private final User alice = new User("alice", "Alice Chen", "alice@usc.edu", "1111111111");
    private final User bob = new User("bob", "Bob Lee", "bob@usc.edu", "2222222222");
    private final User carol = new User("carol", "Carol Diaz", "carol@usc.edu", "3333333333");
    private final Group roadTrip = new Group(GROUP, "Road Trip", "Spring break drive", "bob",
            Arrays.asList("alice", "bob", "carol"), 1);
    private FakeReminders reminders;

    private void install(String uid, Reminder... existing) {
        // Alice paid $22.00 for gas split with Bob: Bob owes Alice $11.00, Carol owes nothing.
        Expense gas = new Expense("e1", GROUP, "alice", "2026-12-01", 5, "", "Gas", 2200,
                Category.TRANSPORTATION, "alice", SplitMethod.EQUAL,
                Arrays.asList(new Share("alice", 1100), new Share("bob", 1100)));
        reminders = new FakeReminders(existing);
        TestSplitSmartApp app = ApplicationProvider.getApplicationContext();
        app.setContainer(new AppContainer(new FakeAuth(uid), new FakeUsers(alice, bob, carol),
                new FakeGroups(roadTrip), new FakeTransactions().with(GROUP, Arrays.asList(gas)),
                reminders, new FakeReceipts(), new DateProvider()));
    }

    @Before
    public void cleanScreenshots() {
        new File("build/outputs/screens").mkdirs();
    }

    @Test
    public void balancePageSendsAReminderToAMemberWhoOwesYou() throws IOException {
        install("alice");
        Activity activity = Robolectric.buildActivity(GroupDetailActivity.class,
                GroupDetailActivity.newIntent(ApplicationProvider.getApplicationContext(), GROUP,
                        GroupDetailActivity.TAB_BALANCES, false)).setup().get();
        idle();
        View bobRow = rowFor(activity, "Bob Lee");
        View carolRow = rowFor(activity, "Carol Diaz");
        assertEquals(View.VISIBLE, bobRow.findViewById(R.id.balance_remind_button).getVisibility());
        assertEquals(View.GONE, carolRow.findViewById(R.id.balance_remind_button).getVisibility());
        screenshot(activity.getWindow().getDecorView(), "1-balances-remind-button");

        bobRow.findViewById(R.id.balance_remind_button).performClick();
        idle();
        Dialog dialog = ShadowDialog.getLatestDialog();
        assertNotNull(dialog);
        TextView summary = dialog.findViewById(R.id.reminder_dialog_summary);
        assertTrue(summary.getText().toString().contains("$11.00"));
        assertTrue(summary.getText().toString().contains("Road Trip"));
        ((EditText) dialog.findViewById(R.id.reminder_dialog_message))
                .setText("Gas money from Saturday when you get a chance!");
        idle();
        screenshot(dialog.getWindow().getDecorView(), "2-remind-dialog");
        ((AlertDialog) dialog).getButton(DialogInterface.BUTTON_POSITIVE).performClick();
        idle();

        assertEquals(1, reminders.stored.size());
        Reminder sent = reminders.stored.get(0);
        assertEquals("bob", sent.getRecipientId());
        assertEquals(1100, sent.getAmountCents());
        assertEquals("Road Trip", sent.getGroupName());
        bobRow = rowFor(activity, "Bob Lee");
        TextView reminded = bobRow.findViewById(R.id.balance_reminded);
        assertEquals(View.VISIBLE, reminded.getVisibility());
        assertEquals("Reminded just now", reminded.getText().toString());
        screenshot(activity.getWindow().getDecorView(), "3-balances-after-reminder");
    }

    @Test
    public void homeScreenShowsUnreadCountAndOpensTheInbox() throws IOException {
        long now = System.currentTimeMillis();
        install("bob",
                new Reminder("r1", GROUP, "Road Trip", "alice", "bob", 1100, "Gas money", now, false),
                new Reminder("r2", "g2", "Dinner Club", "carol", "bob", 400, "", now - 86_400_000L,
                        false));
        Activity home = Robolectric.buildActivity(GroupListActivity.class).setup().get();
        idle();
        TextView badge = home.findViewById(R.id.reminders_badge);
        assertEquals(View.VISIBLE, badge.getVisibility());
        assertEquals("2", badge.getText().toString());
        screenshot(home.getWindow().getDecorView(), "4-home-unread-badge");

        home.findViewById(R.id.action_reminders).performClick();
        Intent next = shadowOf(home).getNextStartedActivity();
        assertEquals(RemindersActivity.class.getName(), next.getComponent().getClassName());
    }

    @Test
    public void inboxShowsSenderAmountGroupAndTogglesReadState() throws IOException {
        long now = System.currentTimeMillis();
        install("bob",
                new Reminder("r1", GROUP, "Road Trip", "alice", "bob", 1100,
                        "Gas money from Saturday when you get a chance!", now - 120_000L, false),
                new Reminder("r2", "g2", "Dinner Club", "carol", "bob", 400, "",
                        now - 3 * 86_400_000L, true));
        Activity inbox = Robolectric.buildActivity(RemindersActivity.class).setup().get();
        idle();
        RecyclerView list = inbox.findViewById(R.id.reminders_list);
        assertEquals(2, list.getAdapter().getItemCount());
        View first = list.findViewHolderForAdapterPosition(0).itemView;
        assertEquals("Alice Chen reminded you to pay them back",
                text(first, R.id.reminder_title));
        assertEquals("Amount owed: $11.00", text(first, R.id.reminder_amount));
        assertEquals("Group: Road Trip", text(first, R.id.reminder_group));
        assertEquals(View.VISIBLE, first.findViewById(R.id.reminder_unread_dot).getVisibility());
        screenshot(inbox.getWindow().getDecorView(), "5-inbox");

        first.findViewById(R.id.reminder_toggle_read).performClick();
        idle();
        assertTrue(reminders.find("r1").isRead());
        first = list.findViewHolderForAdapterPosition(0).itemView;
        assertEquals("Mark as unread", text(first, R.id.reminder_toggle_read));
        assertEquals(View.GONE, first.findViewById(R.id.reminder_unread_dot).getVisibility());

        first.findViewById(R.id.reminder_toggle_read).performClick();
        idle();
        inbox.findViewById(R.id.reminders_filter_unread).performClick();
        idle();
        assertEquals(1, list.getAdapter().getItemCount());
        screenshot(inbox.getWindow().getDecorView(), "6-inbox-unread-filter");

        first = list.findViewHolderForAdapterPosition(0).itemView;
        first.findViewById(R.id.reminder_settle).performClick();
        Intent settle = shadowOf(inbox).getNextStartedActivity();
        assertEquals(SettlementFormActivity.class.getName(),
                settle.getComponent().getClassName());
    }

    // ---- Helpers ----

    private static void idle() {
        shadowOf(Looper.getMainLooper()).idle();
    }

    private static String text(View parent, int id) {
        return ((TextView) parent.findViewById(id)).getText().toString();
    }

    /** The balance row whose name matches, from the balance page's list of rows. */
    private static View rowFor(Activity activity, String name) {
        ViewGroup rows = activity.findViewById(R.id.balance_rows);
        for (int i = 0; i < rows.getChildCount(); i++) {
            View row = rows.getChildAt(i);
            if (name.equals(text(row, R.id.balance_name))) {
                return row;
            }
        }
        throw new AssertionError("No balance row for " + name);
    }

    private static void screenshot(View root, String name) throws IOException {
        if (root.getWidth() == 0 || root.getHeight() == 0) {
            return;
        }
        Bitmap bitmap = Bitmap.createBitmap(root.getWidth(), root.getHeight(),
                Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bitmap));
        try (FileOutputStream out = new FileOutputStream(
                new File("build/outputs/screens", name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
