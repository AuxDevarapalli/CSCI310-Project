package com.team04.splitsmart.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Project 2.5: the payment reminder model. */
public class ReminderTest {
    private final Reminder reminder = new Reminder(null, "g1", "Road Trip", "alice", "bob", 1100,
            "  Venmo me  ", 42, false);

    @Test
    public void messageIsTrimmedAndMissingTextBecomesEmpty() {
        assertEquals("Venmo me", reminder.getMessage());
        assertTrue(reminder.hasMessage());
        Reminder blank = new Reminder("r", "g1", null, "alice", "bob", 1, null, 0, false);
        assertEquals("", blank.getMessage());
        assertEquals("", blank.getGroupName());
        assertFalse(blank.hasMessage());
    }

    @Test
    public void knowsWhoSentItAndWhoItIsFor() {
        assertTrue(reminder.isSentBy("alice"));
        assertFalse(reminder.isSentBy("bob"));
        assertTrue(reminder.isFor("bob"));
        assertFalse(reminder.isFor(null));
    }

    @Test
    public void withReadAndWithIdOnlyChangeThatField() {
        Reminder saved = reminder.withId("r7");
        Reminder read = saved.withRead(true);
        assertEquals("r7", read.getId());
        assertTrue(read.isRead());
        assertFalse(saved.isRead());
        assertEquals(saved.getAmountCents(), read.getAmountCents());
        assertEquals(saved.getCreatedAt(), read.getCreatedAt());
        assertNotEquals(saved, read);
        assertEquals(saved, read.withRead(false));
        assertEquals(saved.hashCode(), read.withRead(false).hashCode());
    }
}
