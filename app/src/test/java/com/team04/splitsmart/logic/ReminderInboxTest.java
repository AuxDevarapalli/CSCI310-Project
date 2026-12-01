package com.team04.splitsmart.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.team04.splitsmart.logic.reminder.ReminderInbox;
import com.team04.splitsmart.model.Reminder;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Project 2.5: sorting, counting and filtering of payment reminders. */
public class ReminderInboxTest {

    private static Reminder reminder(String id, String sender, String recipient, String group,
                                     long createdAt, boolean read) {
        return new Reminder(id, group, "Road Trip", sender, recipient, 1100, "", createdAt, read);
    }

    private final Reminder older = reminder("r1", "bob", "alice", "g1", 100, true);
    private final Reminder newer = reminder("r2", "carol", "alice", "g1", 300, false);
    private final Reminder middle = reminder("r3", "bob", "alice", "g2", 200, false);

    @Test
    public void newestFirstSortsByTimeAndLeavesTheInputUnchanged() {
        List<Reminder> input = Arrays.asList(older, newer, middle);
        assertEquals(Arrays.asList(newer, middle, older), ReminderInbox.newestFirst(input));
        assertEquals(Arrays.asList(older, newer, middle), input);
        assertTrue(ReminderInbox.newestFirst(null).isEmpty());
    }

    @Test
    public void remindersSentInTheSameMillisecondHaveAStableOrder() {
        Reminder a = reminder("a", "bob", "alice", "g1", 500, false);
        Reminder b = reminder("b", "bob", "alice", "g1", 500, false);
        assertEquals(Arrays.asList(a, b), ReminderInbox.newestFirst(Arrays.asList(b, a)));
    }

    @Test
    public void unreadCountIgnoresReadReminders() {
        assertEquals(2, ReminderInbox.unreadCount(Arrays.asList(older, newer, middle)));
        assertEquals(0, ReminderInbox.unreadCount(Collections.singletonList(older)));
        assertEquals(0, ReminderInbox.unreadCount(null));
    }

    @Test
    public void filterCanShowOnlyUnreadReminders() {
        List<Reminder> all = Arrays.asList(older, newer, middle);
        assertEquals(Arrays.asList(newer, middle, older), ReminderInbox.filter(all, false));
        assertEquals(Arrays.asList(newer, middle), ReminderInbox.filter(all, true));
    }

    @Test
    public void unreadIdsAndSenderIdsAreCollectedOnce() {
        List<Reminder> all = Arrays.asList(older, newer, middle);
        assertEquals(Arrays.asList("r2", "r3"), ReminderInbox.unreadIds(all));
        assertEquals(Arrays.asList("bob", "carol"), ReminderInbox.senderIds(all));
    }

    @Test
    public void lastSentByRecipientKeepsTheLatestReminderPerMemberInOneGroup() {
        List<Reminder> sent = Arrays.asList(
                reminder("s1", "alice", "bob", "g1", 100, false),
                reminder("s2", "alice", "bob", "g1", 400, false),
                reminder("s3", "alice", "carol", "g1", 250, true),
                reminder("s4", "alice", "bob", "g2", 900, false),   // another group
                reminder("s5", "david", "bob", "g1", 999, false));  // another sender
        Map<String, Long> last = ReminderInbox.lastSentByRecipient(sent, "alice", "g1");
        assertEquals(2, last.size());
        assertEquals(Long.valueOf(400), last.get("bob"));
        assertEquals(Long.valueOf(250), last.get("carol"));
        assertTrue(ReminderInbox.lastSentByRecipient(sent, null, "g1").isEmpty());
    }
}
