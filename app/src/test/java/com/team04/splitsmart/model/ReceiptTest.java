package com.team04.splitsmart.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Project 2.5: the receipt photo model. */
public class ReceiptTest {
    private final byte[] jpeg = {1, 2, 3};

    @Test
    public void savedAsKeepsThePhotoAndChangesOnlyTheIdAndExpense() {
        Receipt draft = new Receipt(null, "g1", null, "alice", 5, 640, 480, jpeg);
        Receipt saved = draft.savedAs("r1", "e1");
        assertEquals("r1", saved.getId());
        assertEquals("e1", saved.getTransactionId());
        assertEquals("g1", saved.getGroupId());
        assertEquals(640, saved.getWidth());
        assertEquals(480, saved.getHeight());
        assertTrue(saved.hasImage());
        assertNotEquals(draft, saved);
        assertEquals(saved, draft.savedAs("r1", "e1"));
        assertEquals(saved.hashCode(), draft.savedAs("r1", "e1").hashCode());
    }

    @Test
    public void aMissingImageIsEmptyAndUploaderIsChecked() {
        Receipt receipt = new Receipt("r1", "g1", "e1", "bob", 0, 1, 1, null);
        assertFalse(receipt.hasImage());
        assertEquals(0, receipt.getImage().length);
        assertTrue(receipt.isUploadedBy("bob"));
        assertFalse(receipt.isUploadedBy(null));
        assertTrue(Receipt.MAX_IMAGE_BYTES < 1024 * 1024);
    }
}
