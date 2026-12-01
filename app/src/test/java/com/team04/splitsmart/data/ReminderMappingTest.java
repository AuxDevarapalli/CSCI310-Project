package com.team04.splitsmart.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import com.team04.splitsmart.model.Reminder;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/** Project 2.5: reminders are written and read with the field names in firestore.rules. */
public class ReminderMappingTest {

    @Test
    public void reminderToMapWritesExactlyTheFieldsTheRulesAllow() {
        Reminder reminder = new Reminder(null, "g1", "Road Trip", "alice", "bob", 1100,
                "Venmo me", 1234L, false);
        Map<String, Object> map = FirestoreMapper.reminderToMap(reminder);
        assertEquals(8, map.size());
        assertEquals("g1", map.get(FirestoreMapper.GROUP_ID));
        assertEquals("Road Trip", map.get(FirestoreMapper.GROUP_NAME));
        assertEquals("alice", map.get(FirestoreMapper.SENDER_ID));
        assertEquals("bob", map.get(FirestoreMapper.RECIPIENT_ID));
        assertEquals(1100L, map.get(FirestoreMapper.AMOUNT_CENTS));
        assertEquals("Venmo me", map.get(FirestoreMapper.MESSAGE));
        assertEquals(1234L, map.get(FirestoreMapper.CREATED_AT));
        assertEquals(false, map.get(FirestoreMapper.READ));
    }

    @Test
    public void mappingRoundTripsAndKeepsTheDocumentId() {
        Reminder original = new Reminder(null, "g1", "Road Trip", "alice", "bob", 1100,
                "Venmo me", 1234L, true);
        Reminder parsed = FirestoreMapper.toReminder("r1",
                FirestoreMapper.reminderToMap(original));
        assertEquals(original.withId("r1"), parsed);
    }

    @Test
    public void missingOrMalformedFieldsGetSafeDefaults() {
        Map<String, Object> data = new HashMap<>();
        data.put(FirestoreMapper.SENDER_ID, "alice");
        data.put(FirestoreMapper.AMOUNT_CENTS, "lots");
        data.put(FirestoreMapper.READ, "yes");
        Reminder parsed = FirestoreMapper.toReminder("r2", data);
        assertEquals("alice", parsed.getSenderId());
        assertNull(parsed.getRecipientId());
        assertEquals(0, parsed.getAmountCents());
        assertEquals("", parsed.getMessage());
        assertFalse(parsed.isRead());
        assertEquals("", FirestoreMapper.toReminder("r3", null).getGroupName());
    }
}
