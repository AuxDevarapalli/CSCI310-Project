package com.team04.splitsmart.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.team04.splitsmart.logic.validation.InputValidator;
import com.team04.splitsmart.logic.validation.ValidationResult;
import com.team04.splitsmart.model.Reminder;

import org.junit.Test;

/** Project 2.5: who can be reminded, and how long the optional message may be. */
public class ReminderValidationTest {
    private final InputValidator validator = new InputValidator();

    @Test
    public void aMemberWhoOwesMoneyCanBeReminded() {
        assertTrue(validator.validateReminder("alice", "bob", 1100, "Venmo me").isValid());
        assertTrue(validator.validateReminder("alice", "bob", 1, null).isValid());
    }

    @Test
    public void nobodyCanBeRemindedWhenTheyOweNothing() {
        ValidationResult zero = validator.validateReminder("alice", "bob", 0, "");
        assertFalse(zero.isValid());
        assertEquals(ValidationResult.FIELD_RECEIVER, zero.getField());
        assertFalse(validator.validateReminder("alice", "bob", -500, "").isValid());
    }

    @Test
    public void youCannotRemindYourselfOrNobody() {
        assertFalse(validator.validateReminder("alice", "alice", 1100, "").isValid());
        assertFalse(validator.validateReminder("alice", null, 1100, "").isValid());
        assertFalse(validator.validateReminder("alice", "", 1100, "").isValid());
    }

    @Test
    public void theMessageMayBeAtMost200CharactersAfterTrimming() {
        String max = "x".repeat(Reminder.MAX_MESSAGE_LENGTH);
        assertTrue(validator.validateReminder("alice", "bob", 100, max).isValid());
        assertTrue(validator.validateReminder("alice", "bob", 100, "  " + max + "  ").isValid());
        ValidationResult tooLong = validator.validateReminder("alice", "bob", 100, max + "y");
        assertFalse(tooLong.isValid());
        assertEquals(ValidationResult.FIELD_NOTE, tooLong.getField());
    }
}
