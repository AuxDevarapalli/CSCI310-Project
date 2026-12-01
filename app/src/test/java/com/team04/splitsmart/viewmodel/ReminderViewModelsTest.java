package com.team04.splitsmart.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.team04.splitsmart.data.FakeRepositories.FakeAuth;
import com.team04.splitsmart.data.FakeRepositories.FakeGroups;
import com.team04.splitsmart.data.FakeRepositories.FakeReminders;
import com.team04.splitsmart.data.FakeRepositories.FakeTransactions;
import com.team04.splitsmart.data.FakeRepositories.FakeUsers;
import com.team04.splitsmart.logic.balance.BalanceCalculator;
import com.team04.splitsmart.logic.validation.DateProvider;
import com.team04.splitsmart.logic.validation.InputValidator;
import com.team04.splitsmart.model.Category;
import com.team04.splitsmart.model.Expense;
import com.team04.splitsmart.model.Group;
import com.team04.splitsmart.model.Reminder;
import com.team04.splitsmart.model.Share;
import com.team04.splitsmart.model.SplitMethod;
import com.team04.splitsmart.model.User;

import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Project 2.5: the in-app reminder flows, end to end through the ViewModels with in-memory
 * repositories: sending from the balance page, the live unread badge on the home screen, and
 * the inbox (read / unread, filter, mark all as read, delete).
 */
public class ReminderViewModelsTest {
    @Rule
    public InstantTaskExecutorRule instantLiveData = new InstantTaskExecutorRule();

    private static final long NOW = Instant.parse("2026-12-01T20:00:00Z").toEpochMilli();
    private static final String GROUP = "g1";

    private final User alice = new User("alice", "Alice", "alice@usc.edu", "1111111111");
    private final User bob = new User("bob", "Bob", "bob@usc.edu", "2222222222");
    private final User carol = new User("carol", "Carol", "carol@usc.edu", "3333333333");
    private final Group roadTrip = new Group(GROUP, "Road Trip", "", "bob",
            Arrays.asList("alice", "bob", "carol"), 1);
    private final DateProvider dates =
            new DateProvider(Clock.fixed(Instant.ofEpochMilli(NOW), ZoneId.of("UTC")));

    /** Alice paid $20.00 for gas split with Bob, so Bob owes Alice $10.00; Carol owes nothing. */
    private FakeTransactions gasMoney() {
        Expense gas = new Expense("e1", GROUP, "alice", "2026-12-01", 5, "", "Gas", 2000,
                Category.TRANSPORTATION, "alice", SplitMethod.EQUAL,
                Arrays.asList(new Share("alice", 1000), new Share("bob", 1000)));
        return new FakeTransactions().with(GROUP, Arrays.asList(gas));
    }

    private BalanceViewModel balancePageFor(String uid, FakeReminders reminders) {
        BalanceViewModel viewModel = new BalanceViewModel(new FakeAuth(uid),
                new FakeGroups(roadTrip), new FakeUsers(alice, bob, carol), gasMoney(), reminders,
                new BalanceCalculator(), new InputValidator(), dates);
        viewModel.loadBalances(GROUP);
        return viewModel;
    }

    private static Reminder received(String id, String sender, long createdAt, boolean read) {
        return new Reminder(id, GROUP, "Road Trip", sender, "alice", 1000, "", createdAt, read);
    }

    // ---- Sending (balance page) ----

    @Test
    public void sendingARemindersStoresTheCurrentDebtGroupAndMessage() {
        FakeReminders reminders = new FakeReminders();
        BalanceViewModel viewModel = balancePageFor("alice", reminders);

        viewModel.sendReminder("bob", "  Gas money when you can  ");

        assertEquals(1, reminders.stored.size());
        Reminder sent = reminders.stored.get(0);
        assertEquals("alice", sent.getSenderId());
        assertEquals("bob", sent.getRecipientId());
        assertEquals(1000, sent.getAmountCents());
        assertEquals(GROUP, sent.getGroupId());
        assertEquals("Road Trip", sent.getGroupName());
        assertEquals("Gas money when you can", sent.getMessage());
        assertEquals(NOW, sent.getCreatedAt());
        assertFalse(sent.isRead());
        assertEquals("Bob", viewModel.getReminderSent().getValue().getContentIfNotHandled());
        assertEquals(Long.valueOf(NOW), viewModel.getLastReminded().getValue().get("bob"));
    }

    @Test
    public void membersWhoOweNothingCannotBeReminded() {
        FakeReminders reminders = new FakeReminders();
        BalanceViewModel carolOwesNothing = balancePageFor("alice", reminders);
        carolOwesNothing.sendReminder("carol", "");
        assertTrue(reminders.stored.isEmpty());
        assertNotNull(carolOwesNothing.getError().getValue());

        // Bob owes Alice, so Bob cannot "remind" Alice.
        BalanceViewModel bobsPage = balancePageFor("bob", reminders);
        bobsPage.sendReminder("alice", "");
        assertTrue(reminders.stored.isEmpty());
        assertTrue(bobsPage.getError().getValue().peekContent().contains("does not owe you"));
    }

    @Test
    public void aMessageOver200CharactersIsRefused() {
        FakeReminders reminders = new FakeReminders();
        BalanceViewModel viewModel = balancePageFor("alice", reminders);
        viewModel.sendReminder("bob", "x".repeat(201));
        assertTrue(reminders.stored.isEmpty());
        assertTrue(viewModel.getError().getValue().peekContent().contains("200"));
    }

    @Test
    public void aFailedSendShowsTheErrorAndCanBeRetried() {
        FakeReminders reminders = new FakeReminders();
        reminders.failNextWrite = true;
        BalanceViewModel viewModel = balancePageFor("alice", reminders);

        viewModel.sendReminder("bob", "");
        assertTrue(reminders.stored.isEmpty());
        assertEquals("You don't have permission to do that.",
                viewModel.getError().getValue().getContentIfNotHandled());
        assertNull(viewModel.getLastReminded().getValue().get("bob"));

        viewModel.sendReminder("bob", "");
        assertEquals(1, reminders.stored.size());
    }

    @Test
    public void theBalancePageShowsWhenEachMemberWasLastReminded() {
        FakeReminders reminders = new FakeReminders(
                new Reminder("old", GROUP, "Road Trip", "alice", "bob", 1000, "", 100, true),
                new Reminder("new", GROUP, "Road Trip", "alice", "bob", 1000, "", 700, false),
                new Reminder("other", "g2", "Dinner Club", "alice", "bob", 500, "", 900, false));
        BalanceViewModel viewModel = balancePageFor("alice", reminders);
        Map<String, Long> last = viewModel.getLastReminded().getValue();
        assertEquals(1, last.size());
        assertEquals(Long.valueOf(700), last.get("bob"));
    }

    // ---- Home-screen badge ----

    @Test
    public void theHomeScreenBadgeCountsUnreadRemindersLive() {
        FakeReminders reminders = new FakeReminders(received("r1", "bob", 10, true),
                received("r2", "carol", 20, false));
        GroupListViewModel home = new GroupListViewModel(new FakeAuth("alice"),
                new FakeGroups(roadTrip), gasMoney(), reminders, new BalanceCalculator());
        home.startLiveUpdates();
        assertEquals(Integer.valueOf(1), home.getUnreadReminders().getValue());

        reminders.deliver(received("r3", "bob", 30, false));   // sent from Bob's phone
        assertEquals(Integer.valueOf(2), home.getUnreadReminders().getValue());

        home.onCleared();
        assertTrue(reminders.inboxListener.removed);
    }

    // ---- Inbox ----

    private RemindersViewModel inbox(FakeReminders reminders) {
        RemindersViewModel viewModel = new RemindersViewModel(new FakeAuth("alice"),
                new FakeUsers(alice, bob, carol), reminders);
        viewModel.start();
        return viewModel;
    }

    @Test
    public void theInboxListsReceivedRemindersNewestFirstWithSenderNames() {
        FakeReminders reminders = new FakeReminders(received("r1", "bob", 10, true),
                received("r2", "carol", 20, false),
                new Reminder("x", GROUP, "Road Trip", "alice", "bob", 1000, "", 30, false));
        RemindersViewModel viewModel = inbox(reminders);

        List<ReminderItem> items = viewModel.getItems().getValue();
        assertEquals(2, items.size());
        assertEquals("r2", items.get(0).getReminder().getId());
        assertEquals("Carol", items.get(0).getSenderName());
        assertEquals("Bob", items.get(1).getSenderName());
        assertEquals(Integer.valueOf(1), viewModel.getUnreadCount().getValue());
        assertEquals(Integer.valueOf(2), viewModel.getTotalCount().getValue());
    }

    @Test
    public void remindersCanBeMarkedReadAndUnreadAndFiltered() {
        FakeReminders reminders = new FakeReminders(received("r1", "bob", 10, true),
                received("r2", "carol", 20, false));
        RemindersViewModel viewModel = inbox(reminders);

        viewModel.setUnreadOnly(true);
        assertEquals(1, viewModel.getItems().getValue().size());

        Reminder unread = viewModel.getItems().getValue().get(0).getReminder();
        viewModel.toggleRead(unread);
        assertTrue(reminders.find("r2").isRead());
        assertEquals(Integer.valueOf(0), viewModel.getUnreadCount().getValue());
        assertTrue(viewModel.getItems().getValue().isEmpty());

        viewModel.setUnreadOnly(false);
        Reminder nowRead = viewModel.getItems().getValue().get(0).getReminder();
        viewModel.toggleRead(nowRead);
        assertFalse(reminders.find("r2").isRead());
        assertEquals(Integer.valueOf(1), viewModel.getUnreadCount().getValue());
    }

    @Test
    public void openingAReminderMarksItReadButNeverMarksItUnread() {
        FakeReminders reminders = new FakeReminders(received("r1", "bob", 10, true),
                received("r2", "carol", 20, false));
        RemindersViewModel viewModel = inbox(reminders);
        viewModel.markRead(reminders.find("r2"));
        viewModel.markRead(reminders.find("r1"));
        assertTrue(reminders.find("r2").isRead());
        assertTrue(reminders.find("r1").isRead());
    }

    @Test
    public void markAllReadUpdatesEveryUnreadReminder() {
        FakeReminders reminders = new FakeReminders(received("r1", "bob", 10, false),
                received("r2", "carol", 20, false), received("r3", "bob", 30, true));
        RemindersViewModel viewModel = inbox(reminders);

        viewModel.markAllRead();
        for (Reminder reminder : reminders.stored) {
            assertTrue(reminder.isRead());
        }
        assertEquals("Marked 2 reminders as read",
                viewModel.getInfo().getValue().getContentIfNotHandled());

        viewModel.markAllRead();
        assertEquals("All reminders are already read",
                viewModel.getInfo().getValue().getContentIfNotHandled());
    }

    @Test
    public void aFailedReadChangeIsRolledBack() {
        FakeReminders reminders = new FakeReminders(received("r1", "bob", 10, false));
        RemindersViewModel viewModel = inbox(reminders);
        reminders.failNextWrite = true;
        viewModel.toggleRead(reminders.find("r1"));
        assertFalse(viewModel.getItems().getValue().get(0).getReminder().isRead());
        assertEquals(Integer.valueOf(1), viewModel.getUnreadCount().getValue());
        assertNotNull(viewModel.getError().getValue());
    }

    @Test
    public void newRemindersAppearLiveAndCanBeDeleted() {
        FakeReminders reminders = new FakeReminders(received("r1", "bob", 10, true));
        RemindersViewModel viewModel = inbox(reminders);

        reminders.deliver(received("r9", "carol", 99, false));
        assertEquals("r9", viewModel.getItems().getValue().get(0).getReminder().getId());
        assertEquals(Integer.valueOf(1), viewModel.getUnreadCount().getValue());

        viewModel.delete(reminders.find("r9"));
        assertNull(reminders.find("r9"));
        assertEquals(1, viewModel.getItems().getValue().size());
        assertEquals("Reminder deleted", viewModel.getInfo().getValue().getContentIfNotHandled());

        viewModel.onCleared();
        assertTrue(reminders.inboxListener.removed);
    }
}
