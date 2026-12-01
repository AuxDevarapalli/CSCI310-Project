package com.team04.splitsmart.data;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.firebase.firestore.Blob;
import com.team04.splitsmart.model.Receipt;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/** Project 2.5: receipt photos are stored with the field names checked by firestore.rules. */
public class ReceiptMappingTest {
    private final byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, 1, 2, 3, (byte) 0xFF, (byte) 0xD9};

    @Test
    public void receiptToMapWritesExactlyTheFieldsTheRulesAllow() {
        Receipt receipt = new Receipt(null, "g1", "e1", "alice", 99L, 1200, 1600, jpeg);
        Map<String, Object> map = FirestoreMapper.receiptToMap(receipt);
        assertEquals(6, map.size());
        assertEquals("e1", map.get(FirestoreMapper.TRANSACTION_ID));
        assertEquals("alice", map.get(FirestoreMapper.UPLOADER_ID));
        assertEquals(99L, map.get(FirestoreMapper.CREATED_AT));
        assertEquals(1200L, map.get(FirestoreMapper.WIDTH));
        assertEquals(1600L, map.get(FirestoreMapper.HEIGHT));
        assertArrayEquals(jpeg, ((Blob) map.get(FirestoreMapper.IMAGE)).toBytes());
    }

    @Test
    public void mappingRoundTripsWithTheDocumentIdAndGroup() {
        Receipt receipt = new Receipt(null, "g1", "e1", "alice", 99L, 1200, 1600, jpeg);
        Receipt parsed = FirestoreMapper.toReceipt("r1", "g1",
                FirestoreMapper.receiptToMap(receipt));
        assertEquals(receipt.savedAs("r1", "e1"), parsed);
        assertTrue(parsed.hasImage());
        assertTrue(parsed.isUploadedBy("alice"));
    }

    @Test
    public void aMissingImageBecomesAnEmptyReceipt() {
        Map<String, Object> data = new HashMap<>();
        data.put(FirestoreMapper.TRANSACTION_ID, "e1");
        data.put(FirestoreMapper.IMAGE, "not bytes");
        Receipt parsed = FirestoreMapper.toReceipt("r2", "g1", data);
        assertFalse(parsed.hasImage());
        assertEquals(0, parsed.getWidth());
        assertEquals("e1", parsed.getTransactionId());
    }
}
